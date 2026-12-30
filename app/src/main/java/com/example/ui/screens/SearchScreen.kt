package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddLink
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ChannelEntity
import com.example.data.model.SeriesGroup
import com.example.data.model.VerificationStatus
import com.example.data.network.AiFinderUiState
import com.example.data.network.M3uRepoSource
import com.example.monetization.StreamMonetizationClassifier
import com.example.ui.components.ChannelListCard
import com.example.ui.components.ChannelLogoBadge
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.LiveSportsProgramCard
import com.example.ui.components.LiveVerificationBadge
import com.example.ui.components.NativeAdFeedCard
import com.example.ui.components.SeriesCollectionCard
import com.example.ui.components.SeriesDetailSheet
import com.example.ui.components.WatchlistPickerSheet
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.VerifiedEmerald
import com.example.ui.viewmodel.OttMainUiState
import com.example.ui.viewmodel.SearchScopeTab
import com.google.android.gms.ads.nativead.NativeAd

@Composable
fun SearchScreen(
    state: OttMainUiState,
    isChannelRestricted: (ChannelEntity) -> Boolean,
    onQueryChange: (String) -> Unit,
    onSelectSearchTab: (SearchScopeTab) -> Unit = {},
    onWatchChannel: (ChannelEntity) -> Unit,
    onToggleFavorite: (ChannelEntity) -> Unit,
    onLoadCoreIndex: () -> Unit,
    onLoadBuiltInSource: (M3uRepoSource) -> Unit,
    onSelectSourceFilter: (String?) -> Unit,
    onImportCustomUrl: (url: String, playIfSingle: Boolean) -> Unit,
    onVerifyDiscovered: (ChannelEntity) -> Unit,
    onVerifyBatch: () -> Unit,
    onToggleVerifiedOnly: () -> Unit,
    onPlayDiscovered: (ChannelEntity) -> Unit,
    onSaveDiscoveredToCloud: (ChannelEntity) -> Unit,
    onDismissDiscoveryMessages: () -> Unit,
    onAskAiFinder: (String) -> Unit = {},
    onClearAiFinder: () -> Unit = {},
    onCreateWatchlist: (String) -> Unit = {},
    onToggleWatchlist: (String, String) -> Unit = { _, _ -> },
    onSubmitRating: (String, Int) -> Unit = { _, _ -> },
    nativeAds: List<NativeAd> = emptyList(),
    modifier: Modifier = Modifier
) {
    val quickTags = listOf(
        "Crime", "Mystery", "Comedy", "Thriller", "Hindi",
        "Horror", "Documentary", "Sci-Fi", "Cricket", "ICC", "Sports", "News"
    )
    val aiStarterPrompts = listOf(
        "Classic mystery noir",
        "Fast-paced thriller in Hindi",
        "Family animation in HD",
        "Live cricket or sports on ICC.tv",
        "Documentaries about nature"
    )
    val selectedTab = state.filters.selectedSearchTab
    var showImportDialog by rememberSaveable { mutableStateOf(false) }
    var customUrlInput by rememberSaveable { mutableStateOf("") }
    var aiPromptInput by rememberSaveable { mutableStateOf("") }
    var watchlistTargetChannel by remember { mutableStateOf<ChannelEntity?>(null) }
    var selectedSeries by remember { mutableStateOf<SeriesGroup?>(null) }
    val isAdminValidator = state.isGlobalAdmin || state.isDemoMode

    val discovery = state.discovery
    val displayedDiscovered = remember(discovery.discoveredResults, discovery.verifiedOnlyFilter) {
        if (discovery.verifiedOnlyFilter) {
            discovery.discoveredResults.filter { it.verificationStatus == VerificationStatus.VERIFIED.name }
        } else {
            discovery.discoveredResults
        }
    }
    val trimmedQuery = state.filters.searchQuery.trim()
    val queryLooksLikeUrl = trimmedQuery.startsWith("http://", ignoreCase = true) ||
        trimmedQuery.startsWith("https://", ignoreCase = true)

    val filteredSeriesMatches = remember(state.seriesGroups, trimmedQuery) {
        if (trimmedQuery.isEmpty()) {
            state.seriesGroups
        } else {
            state.seriesGroups.filter { s ->
                s.title.contains(trimmedQuery, ignoreCase = true) ||
                    s.episodes.any {
                        it.channel.name.contains(trimmedQuery, ignoreCase = true) ||
                            it.channel.genresCsv.contains(trimmedQuery, ignoreCase = true) ||
                            it.channel.language.contains(trimmedQuery, ignoreCase = true)
                    }
            }
        }
    }
    val filteredSportsMatches = remember(state.sportsChannels, trimmedQuery) {
        if (trimmedQuery.isEmpty()) {
            state.sportsChannels
        } else {
            state.sportsChannels.filter { item ->
                val ch = item.channel
                ch.name.contains(trimmedQuery, ignoreCase = true) ||
                    ch.genresCsv.contains(trimmedQuery, ignoreCase = true) ||
                    ch.description.contains(trimmedQuery, ignoreCase = true) ||
                    (item.currentProgram?.title?.contains(trimmedQuery, ignoreCase = true) == true)
            }
        }
    }
    val filteredLiveTvMatches = remember(state.liveTvChannels, trimmedQuery) {
        if (trimmedQuery.isEmpty()) {
            state.liveTvChannels
        } else {
            state.liveTvChannels.filter { item ->
                val ch = item.channel
                ch.name.contains(trimmedQuery, ignoreCase = true) ||
                    ch.countryName.contains(trimmedQuery, ignoreCase = true) ||
                    ch.category.contains(trimmedQuery, ignoreCase = true) ||
                    ch.language.contains(trimmedQuery, ignoreCase = true) ||
                    (item.currentProgram?.title?.contains(trimmedQuery, ignoreCase = true) == true)
            }
        }
    }

    val showMovies = selectedTab == SearchScopeTab.ALL || selectedTab == SearchScopeTab.MOVIES
    val showSeries = selectedTab == SearchScopeTab.SERIES
    val showSports = selectedTab == SearchScopeTab.ALL || selectedTab == SearchScopeTab.SPORTS
    val showLiveTv = selectedTab == SearchScopeTab.LIVE_TV
    val showAllPlayable = selectedTab == SearchScopeTab.ALL
    val showDiscovered = selectedTab == SearchScopeTab.ALL || selectedTab == SearchScopeTab.GITHUB_M3U

    Column(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Search & Watch In-App",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Only movies, series, live sports & streams playable directly on SauraTV",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    OutlinedTextField(
                        value = state.filters.searchQuery,
                        onValueChange = onQueryChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("search_input"),
                        placeholder = { Text("Search playable movies, series, sports (e.g. Anand, ICC, Sherlock)...") },
                        leadingIcon = {
                            Icon(imageVector = Icons.Default.Search, contentDescription = "Search")
                        },
                        trailingIcon = {
                            if (state.filters.searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { onQueryChange("") },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(imageVector = Icons.Default.Clear, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer
                        )
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(quickTags) { tag ->
                            val selected = state.filters.searchQuery.equals(tag, ignoreCase = true)
                            FilterChip(
                                selected = selected,
                                onClick = { onQueryChange(if (selected) "" else tag) },
                                label = { Text(tag) }
                            )
                        }
                    }
                }
            }

            // Ask VYORATV AI Natural-Language Finder
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                    modifier = Modifier.testTag("ask_vyora_ai_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Column {
                                    Text(
                                        text = "Ask SauraTV",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Describe a mood, language, or Live TV topic in plain English",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (state.aiFinderState !is AiFinderUiState.Idle) {
                                TextButton(
                                    onClick = {
                                        aiPromptInput = ""
                                        onClearAiFinder()
                                    },
                                    modifier = Modifier.testTag("ai_finder_clear_button")
                                ) {
                                    Text("Clear")
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = aiPromptInput,
                                onValueChange = { aiPromptInput = it },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("ai_finder_input"),
                                placeholder = { Text("e.g. Classic mystery noir or Hindi live news") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer
                                )
                            )
                            Button(
                                onClick = {
                                    val q = aiPromptInput.trim()
                                    if (q.isNotEmpty()) {
                                        onAskAiFinder(q)
                                    }
                                },
                                enabled = aiPromptInput.isNotBlank() && state.aiFinderState !is AiFinderUiState.Loading,
                                modifier = Modifier
                                    .height(52.dp)
                                    .testTag("ai_finder_submit_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = "Ask SauraTV"
                                )
                            }
                        }

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(aiStarterPrompts) { prompt ->
                                FilterChip(
                                    selected = (state.aiFinderState as? AiFinderUiState.Success)?.query == prompt,
                                    onClick = {
                                        aiPromptInput = prompt
                                        onAskAiFinder(prompt)
                                    },
                                    label = { Text(prompt) },
                                    modifier = Modifier.testTag("ai_starter_chip_${prompt.hashCode()}")
                                )
                            }
                        }

                        when (val aiState = state.aiFinderState) {
                            AiFinderUiState.Idle -> Unit
                            AiFinderUiState.Loading -> {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "Searching verified streams & schedules...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            is AiFinderUiState.Error -> {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = LiveCrimson.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, LiveCrimson.copy(alpha = 0.4f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = aiState.message,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = LiveCrimson,
                                            modifier = Modifier.weight(1f)
                                        )
                                        TextButton(
                                            onClick = {
                                                val q = aiPromptInput.trim()
                                                if (q.isNotEmpty()) onAskAiFinder(q)
                                            }
                                        ) {
                                            Text("Retry")
                                        }
                                    }
                                }
                            }
                            is AiFinderUiState.Success -> {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.38f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = aiState.assistantMessage,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    aiState.matches.forEach { match ->
                                        val ch = match.channel.channel
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainer,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("ai_match_card_${ch.id}")
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(12.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    ChannelLogoBadge(
                                                        logoUrl = ch.logoUrl,
                                                        channelName = ch.name,
                                                        size = 44.dp
                                                    )
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = ch.name,
                                                            style = MaterialTheme.typography.titleSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Text(
                                                            text = "${ch.contentType.label} • ${ch.category} • ${ch.qualityLabel}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = match.reason,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Button(
                                                        onClick = { onWatchChannel(ch) },
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .height(48.dp)
                                                            .testTag("ai_match_play_${ch.id}"),
                                                        shape = RoundedCornerShape(12.dp),
                                                        colors = ButtonDefaults.buttonColors(
                                                            containerColor = MaterialTheme.colorScheme.primary,
                                                            contentColor = MaterialTheme.colorScheme.onPrimary
                                                        )
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.PlayArrow,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                        Spacer(Modifier.width(4.dp))
                                                        Text("Play", fontWeight = FontWeight.Bold)
                                                    }
                                                    OutlinedButton(
                                                        onClick = { watchlistTargetChannel = ch },
                                                        modifier = Modifier
                                                            .height(48.dp)
                                                            .testTag("ai_match_watchlist_${ch.id}"),
                                                        shape = RoundedCornerShape(12.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.PlaylistAdd,
                                                            contentDescription = "Add to Watchlist",
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                        Spacer(Modifier.width(4.dp))
                                                        Text("Watchlist")
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (queryLooksLikeUrl) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AddLink,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Direct Stream / Playlist Link Detected",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = trimmedQuery,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onImportCustomUrl(trimmedQuery, true) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("quick_play_url_button"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Play / Open", fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = { onImportCustomUrl(trimmedQuery, false) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("quick_import_url_button"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("Index Playlist")
                                }
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
                    modifier = Modifier.testTag("m3u_discovery_panel")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Public,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                                Column {
                                    Text(
                                        text = "GitHub & Open M3U8 Engine",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (discovery.totalIndexedStreams > 0) {
                                            "${discovery.totalIndexedStreams} public FTA streams indexed"
                                        } else {
                                            "Public Free-To-Air IPTV-Org & Free-TV directories"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (discovery.totalIndexedStreams > 0) VerifiedEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        if (discovery.isIndexing || discovery.isBatchVerifying) {
                            LinearProgressIndicator(
                                modifier = Modifier.fillMaxWidth(),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        AnimatedVisibility(visible = discovery.statusMessage != null || discovery.errorMessage != null) {
                            val isErr = discovery.errorMessage != null
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isErr) LiveCrimson.copy(alpha = 0.14f) else VerifiedEmerald.copy(alpha = 0.14f),
                                border = BorderStroke(
                                    1.dp,
                                    if (isErr) LiveCrimson.copy(alpha = 0.45f) else VerifiedEmerald.copy(alpha = 0.45f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = discovery.errorMessage ?: discovery.statusMessage.orEmpty(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isErr) LiveCrimson else VerifiedEmerald,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = onDismissDiscoveryMessages,
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Dismiss",
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onLoadCoreIndex,
                                enabled = !discovery.isIndexing,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("load_github_index_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                if (discovery.isIndexing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.Explore,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (discovery.totalIndexedStreams > 0) "Refresh Index" else "Load GitHub Index",
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            OutlinedButton(
                                onClick = { showImportDialog = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("open_custom_m3u_dialog_button"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AddLink,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Custom URL",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterChip(
                                    selected = discovery.selectedSourceFilterId == null,
                                    onClick = { onSelectSourceFilter(null) },
                                    label = { Text("All Indexed") },
                                    modifier = Modifier.testTag("source_chip_all")
                                )
                            }
                            items(discovery.builtInSources, key = { it.id }) { source ->
                                val isLoaded = source.id in discovery.loadedSourceIds
                                val isSelected = discovery.selectedSourceFilterId == source.id
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { onLoadBuiltInSource(source) },
                                    label = { Text(source.name) },
                                    leadingIcon = if (isLoaded) {
                                        {
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = "Loaded",
                                                tint = VerifiedEmerald,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    } else null,
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                    ),
                                    modifier = Modifier.testTag("source_chip_${source.id}")
                                )
                            }
                        }

                        if (isAdminValidator) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = onVerifyBatch,
                                    enabled = !discovery.isBatchVerifying && discovery.discoveredResults.isNotEmpty(),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .testTag("verify_batch_m3u_button")
                                ) {
                                    if (discovery.isBatchVerifying) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.NetworkCheck,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (discovery.isBatchVerifying) "Verifying..." else "Verify Top 15",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                FilterChip(
                                    selected = discovery.verifiedOnlyFilter,
                                    onClick = onToggleVerifiedOnly,
                                    label = { Text("Verified Only") },
                                    leadingIcon = if (discovery.verifiedOnlyFilter) {
                                        {
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = null,
                                                tint = VerifiedEmerald,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    } else null,
                                    modifier = Modifier.testTag("discovery_verified_only_chip")
                                )
                            }
                        }
                    }
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(SearchScopeTab.entries) { tab ->
                        val countSuffix = when (tab) {
                            SearchScopeTab.MOVIES -> " (${state.playableMovieSearchResults.size})"
                            SearchScopeTab.ALL -> ""
                            SearchScopeTab.SERIES -> " (${filteredSeriesMatches.size})"
                            SearchScopeTab.SPORTS -> " (${filteredSportsMatches.size})"
                            SearchScopeTab.LIVE_TV -> " (${filteredLiveTvMatches.size})"
                            SearchScopeTab.GITHUB_M3U -> " (${discovery.totalMatchesInIndex})"
                        }
                        FilterChip(
                            selected = selectedTab == tab,
                            onClick = { onSelectSearchTab(tab) },
                            label = { Text("${tab.label}$countSuffix") },
                            modifier = Modifier.testTag("search_scope_${tab.name.lowercase()}")
                        )
                    }
                }
            }

            val isAdFreeActive = StreamMonetizationClassifier.isAdFreePassActive(state.preferences.adFreePassExpiryMs)
            val searchNativeAd = nativeAds.getOrNull(1) ?: nativeAds.firstOrNull()
            if (searchNativeAd != null && !isAdFreeActive) {
                item {
                    NativeAdFeedCard(
                        nativeAd = searchNativeAd,
                        isAdFreePassActive = false
                    )
                }
            }

            if (showMovies) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (trimmedQuery.isBlank()) "Playable In-App Movies" else "Playable Movie Matches",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${state.playableMovieSearchResults.size} ready to play",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                if (state.playableMovieSearchResults.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            title = "No playable in-app movies matched",
                            subtitle = "Only titles that stream directly inside SauraTV are shown. Try Anand, Nosferatu, Sherlock, Hindi, Comedy, or Mystery.",
                            actionLabel = "Show All Movies",
                            onAction = { onQueryChange("") }
                        )
                    }
                } else {
                    val displayedMovies = if (selectedTab == SearchScopeTab.MOVIES) {
                        state.playableMovieSearchResults
                    } else {
                        state.playableMovieSearchResults.take(15)
                    }
                    items(displayedMovies, key = { "movie_${it.channel.id}" }) { item ->
                        ChannelListCard(
                            item = item,
                            isRestricted = isChannelRestricted(item.channel),
                            onClick = { onWatchChannel(item.channel) },
                            onFavoriteClick = { onToggleFavorite(item.channel) }
                        )
                    }
                }
            }

            if (showSports && filteredSportsMatches.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Live Sports & Matchday Programs",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${filteredSportsMatches.size} live",
                            style = MaterialTheme.typography.labelLarge,
                            color = LiveCrimson
                        )
                    }
                }
                val displayedSports = if (selectedTab == SearchScopeTab.SPORTS) {
                    filteredSportsMatches
                } else {
                    filteredSportsMatches.take(5)
                }
                items(displayedSports, key = { "search_sport_${it.channel.id}" }) { item ->
                    LiveSportsProgramCard(
                        item = item,
                        isRestricted = isChannelRestricted(item.channel),
                        onWatchLive = { onWatchChannel(item.channel) },
                        onFavoriteClick = { onToggleFavorite(item.channel) }
                    )
                }
            } else if (selectedTab == SearchScopeTab.SPORTS && filteredSportsMatches.isEmpty()) {
                item {
                    EmptyStatePanel(
                        title = "No live sports matched",
                        subtitle = "Clear your filter to view ICC.tv Live Cricket, FIFA+ Football, Red Bull TV & more.",
                        actionLabel = "Show All Sports",
                        onAction = { onQueryChange("") }
                    )
                }
            }

            if (showSeries) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Playable Series & Sagas",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${filteredSeriesMatches.size} series",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                if (filteredSeriesMatches.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            title = "No matching series",
                            subtitle = "Clear search to view Aspirants, Kota Factory, Byomkesh, Malgudi Days & Sherlock.",
                            actionLabel = "Show All Series",
                            onAction = { onQueryChange("") }
                        )
                    }
                } else {
                    items(filteredSeriesMatches, key = { "search_series_${it.seriesId}" }) { series ->
                        SeriesCollectionCard(
                            series = series,
                            onClick = { selectedSeries = series },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            if (showLiveTv) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Verified Live TV Channels",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${filteredLiveTvMatches.size} live",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
                if (filteredLiveTvMatches.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            title = "No live channels matched",
                            subtitle = "Clear search to view all verified live broadcasts.",
                            actionLabel = "Show All Live TV",
                            onAction = { onQueryChange("") }
                        )
                    }
                } else {
                    items(filteredLiveTvMatches, key = { "search_live_${it.channel.id}" }) { item ->
                        ChannelListCard(
                            item = item,
                            isRestricted = isChannelRestricted(item.channel),
                            onClick = { onWatchChannel(item.channel) },
                            onFavoriteClick = { onToggleFavorite(item.channel) }
                        )
                    }
                }
            }

            if (showAllPlayable) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (trimmedQuery.isBlank()) "All Playable Channels & Series" else "All In-App Matches",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${state.searchResults.size} playable",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (state.searchResults.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            title = "No in-app matches",
                            subtitle = "Check the GitHub M3U8 Index results below or clear your filter.",
                            actionLabel = "Clear Search",
                            onAction = { onQueryChange("") }
                        )
                    }
                } else {
                    items(state.searchResults, key = { "cur_${it.channel.id}" }) { item ->
                        ChannelListCard(
                            item = item,
                            isRestricted = isChannelRestricted(item.channel),
                            onClick = { onWatchChannel(item.channel) },
                            onFavoriteClick = { onToggleFavorite(item.channel) }
                        )
                    }
                }
            }

            if (showDiscovered) {
                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Internal GitHub & Free M3U8 Streams",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        val matchSummary = if (discovery.totalMatchesInIndex > discovery.discoveredResults.size) {
                            "Showing ${discovery.discoveredResults.size} of ${discovery.totalMatchesInIndex}"
                        } else {
                            "${discovery.totalMatchesInIndex} found"
                        }
                        Text(
                            text = matchSummary,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }

                if (displayedDiscovered.isEmpty()) {
                    item {
                        val hiddenByVerified = discovery.verifiedOnlyFilter && discovery.discoveredResults.isNotEmpty()
                        val subtitle = when {
                            hiddenByVerified -> "Tap \"Verify Top 15\" above to verify playable links before adding or watching."
                            discovery.totalIndexedStreams == 0 -> "Tap \"Load GitHub Index\" or any repository chip above to search thousands of free worldwide M3U8 TV channels."
                            else -> "No indexed M3U8 streams matched \"$trimmedQuery\". Try another keyword or tap another repository chip."
                        }
                        EmptyStatePanel(
                            title = when {
                                hiddenByVerified -> "No Verified Streams Yet"
                                discovery.totalIndexedStreams == 0 -> "M3U8 Index Ready"
                                else -> "No M3U8 matches"
                            },
                            subtitle = subtitle,
                            actionLabel = when {
                                hiddenByVerified -> "Verify Top 15"
                                discovery.totalIndexedStreams == 0 -> "Load GitHub Index"
                                else -> "Show All Indexed"
                            },
                            onAction = {
                                when {
                                    hiddenByVerified -> onVerifyBatch()
                                    discovery.totalIndexedStreams == 0 -> onLoadCoreIndex()
                                    else -> onQueryChange("")
                                }
                            }
                        )
                    }
                } else {
                    items(displayedDiscovered, key = { "m3u_${it.id}" }) { channel ->
                        DiscoveredM3uStreamCard(
                            channel = channel,
                            isAdminValidator = isAdminValidator,
                            isVerifying = channel.id in discovery.verifyingChannelIds,
                            onPlayClick = { onPlayDiscovered(channel) },
                            onVerifyClick = { onVerifyDiscovered(channel) },
                            onSaveClick = { onSaveDiscoveredToCloud(channel) }
                        )
                    }
                }
            }
        }
    }

    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = {
                Text(
                    text = "Import GitHub Repo or M3U8 Link",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Paste a GitHub blob/raw .m3u or .m3u8 playlist URL, a GitHub Gist, or any direct live .m3u8 / .mp4 / YouTube / TikTok URL.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = customUrlInput,
                        onValueChange = { customUrlInput = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("custom_m3u_url_input"),
                        placeholder = { Text("https://github.com/.../playlist.m3u8") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(
                        onClick = {
                            val url = customUrlInput.trim()
                            showImportDialog = false
                            if (url.isNotEmpty()) {
                                onImportCustomUrl(url, false)
                            }
                        }
                    ) {
                        Text("Index All")
                    }
                    Button(
                        onClick = {
                            val url = customUrlInput.trim()
                            showImportDialog = false
                            if (url.isNotEmpty()) {
                                onImportCustomUrl(url, true)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.testTag("confirm_import_m3u_button")
                    ) {
                        Text("Import & Play", fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    watchlistTargetChannel?.let { target ->
        WatchlistPickerSheet(
            streamId = target.id,
            streamTitle = target.name,
            watchlists = state.watchlists,
            onCreateWatchlist = onCreateWatchlist,
            onToggleWatchlist = { watchlistId ->
                onToggleWatchlist(watchlistId, target.id)
            },
            onDismiss = { watchlistTargetChannel = null }
        )
    }

    selectedSeries?.let { series ->
        SeriesDetailSheet(
            series = series,
            watchHistory = state.watchHistory,
            onEpisodeClick = { episodeItem ->
                selectedSeries = null
                onWatchChannel(episodeItem.channel)
            },
            onDismiss = { selectedSeries = null }
        )
    }
}

@Composable
private fun DiscoveredM3uStreamCard(
    channel: ChannelEntity,
    isAdminValidator: Boolean,
    isVerifying: Boolean,
    onPlayClick: () -> Unit,
    onVerifyClick: () -> Unit,
    onSaveClick: () -> Unit
) {
    val status = if (isVerifying) {
        VerificationStatus.CHECKING
    } else {
        VerificationStatus.fromName(channel.verificationStatus)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("discovered_m3u_card_${channel.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ChannelLogoBadge(
                    logoUrl = channel.logoUrl,
                    channelName = channel.name,
                    size = 50.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = channel.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${channel.flagEmoji} ${channel.countryName} • ${channel.category} • ${channel.language}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f))
                        ) {
                            Text(
                                text = channel.sourceOrigin.take(20),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        LiveVerificationBadge(
                            status = status,
                            latencyMs = channel.latencyMs,
                            sourceType = channel.contentType,
                            durationLabel = channel.durationLabel,
                            showLatency = isAdminValidator,
                            qualityLabel = channel.qualityLabel,
                            hasCaptions = channel.hasCaptions
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onPlayClick,
                    enabled = !isVerifying,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("play_m3u_${channel.id}"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    if (isVerifying) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = when {
                            isVerifying -> "Checking..."
                            status == VerificationStatus.VERIFIED -> "Play HD"
                            else -> "Play Stream"
                        },
                        fontWeight = FontWeight.Bold
                    )
                }

                if (isAdminValidator) {
                    OutlinedButton(
                        onClick = onVerifyClick,
                        enabled = !isVerifying,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("verify_m3u_${channel.id}"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        if (isVerifying) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.NetworkCheck,
                                contentDescription = "Verify stream link",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(Modifier.width(4.dp))
                        Text("Verify")
                    }

                    IconButton(
                        onClick = onSaveClick,
                        enabled = !isVerifying,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("save_m3u_${channel.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudUpload,
                            contentDescription = "Publish verified stream to catalog",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}
