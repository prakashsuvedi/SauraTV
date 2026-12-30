package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ChannelEntity
import com.example.data.model.ChannelWithPrograms
import com.example.data.model.DiscoveryHelpers
import com.example.data.model.WatchHistoryEntity
import com.example.data.model.WatchlistEntity
import com.example.data.model.WatchlistFilterType
import com.example.ui.components.ChannelListCard
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.PureWhite
import com.example.ui.theme.VerifiedEmerald
import com.example.ui.viewmodel.OttMainUiState

@Composable
fun FavoritesScreen(
    state: OttMainUiState,
    isChannelRestricted: (ChannelEntity) -> Boolean,
    onWatchChannel: (ChannelEntity) -> Unit,
    onToggleFavorite: (ChannelEntity) -> Unit,
    onResumeChannel: (ChannelEntity, Long) -> Unit = { ch, _ -> onWatchChannel(ch) },
    onRemoveHistoryItem: (String) -> Unit = {},
    onClearAllHistory: () -> Unit = {},
    onCreateWatchlist: (String) -> Unit = {},
    onToggleWatchlist: (watchlistId: String, streamId: String) -> Unit = { _, _ -> },
    onDeleteWatchlist: (String) -> Unit = {},
    onExploreChannels: () -> Unit,
    onExploreMovies: () -> Unit = onExploreChannels,
    onSignInWithGoogle: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var selectedFilter by rememberSaveable { mutableStateOf(WatchlistFilterType.ALL) }
    var showClearHistoryDialog by remember { mutableStateOf(false) }
    var showCreateWatchlistDialog by remember { mutableStateOf(false) }
    var newWatchlistName by remember { mutableStateOf("") }
    var pendingDeleteWatchlist by remember { mutableStateOf<WatchlistEntity?>(null) }
    var expandedWatchlistId by remember { mutableStateOf<String?>(null) }

    val filteredSavedItems = remember(state.favoriteChannels, selectedFilter) {
        DiscoveryHelpers.filterWatchlistChannels(state.favoriteChannels, selectedFilter)
    }

    val savedCountsByFilter = remember(state.favoriteChannels) {
        WatchlistFilterType.entries.associateWith { filter ->
            DiscoveryHelpers.filterWatchlistChannels(state.favoriteChannels, filter).size
        }
    }

    val collectionChannelsById = remember(state.watchlists, state.allChannels) {
        val byId = state.allChannels.associateBy { it.channel.id }
        state.watchlists.associate { list ->
            list.id to list.streamIds.mapNotNull { id -> byId[id] }
        }
    }

    val isCloudSynced = !state.isGuestMode && !state.isDemoMode
    val tabs = listOf(
        "Saved (${state.favoriteChannels.size})",
        "Collections (${state.watchlists.size})",
        "History (${state.watchHistory.size})"
    )

    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.my_watchlist_title),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("watchlist_sync_badge"),
                shape = RoundedCornerShape(12.dp),
                color = if (isCloudSynced) {
                    VerifiedEmerald.copy(alpha = 0.12f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
                border = BorderStroke(
                    0.75.dp,
                    if (isCloudSynced) {
                        VerifiedEmerald.copy(alpha = 0.45f)
                    } else {
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                    }
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (isCloudSynced) Icons.Default.CloudDone else Icons.Default.CloudOff,
                        contentDescription = null,
                        tint = if (isCloudSynced) VerifiedEmerald else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (isCloudSynced) {
                            val accountLabel = state.currentUserEmail.ifBlank { "Google Account" }
                            "Synced with Firestore • $accountLabel"
                        } else {
                            "Saved on device • Sign in with Google to sync"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isCloudSynced) VerifiedEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (!isCloudSynced) {
                        TextButton(
                            onClick = onSignInWithGoogle,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.testTag("watchlist_google_signin_button")
                        ) {
                            Text("Sign In", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        PrimaryTabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = {
                        Text(
                            text = title,
                            fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    modifier = Modifier.testTag("library_tab_$index")
                )
            }
        }

        when (selectedTab) {
            0 -> {
                // Tab 0: Saved FAST Channels, Movies & Series
                Column(modifier = Modifier.weight(1f)) {
                    if (state.favoriteChannels.isNotEmpty()) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(WatchlistFilterType.entries) { filter ->
                                val count = savedCountsByFilter[filter] ?: 0
                                val label = if (filter == WatchlistFilterType.ALL) {
                                    "${filter.label} ($count)"
                                } else {
                                    "${filter.label} ($count)"
                                }
                                FilterChip(
                                    selected = selectedFilter == filter,
                                    onClick = { selectedFilter = filter },
                                    label = { Text(label, maxLines = 1) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    modifier = Modifier.testTag("watchlist_filter_${filter.name.lowercase()}")
                                )
                            }
                        }
                    }

                    if (state.favoriteChannels.isEmpty()) {
                        EmptyLibraryPlaceholder(
                            icon = Icons.Default.Bookmarks,
                            title = "Your Watchlist is empty",
                            subtitle = "Bookmark any FAST TV channel, movie, series, or YouTube stream to access it anytime across your devices.",
                            actionLabel = "Explore Live TV & Sports",
                            onAction = onExploreChannels,
                            secondaryActionLabel = "Browse Free Movies",
                            onSecondaryAction = onExploreMovies
                        )
                    } else if (filteredSavedItems.isEmpty()) {
                        EmptyLibraryPlaceholder(
                            icon = Icons.Default.Bookmarks,
                            title = "No ${selectedFilter.label} saved",
                            subtitle = "Switch filters to view your other saved streams or browse the catalog to add more.",
                            actionLabel = "Show All Saved",
                            onAction = { selectedFilter = WatchlistFilterType.ALL }
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(filteredSavedItems, key = { it.channel.id }) { item ->
                                ChannelListCard(
                                    item = item,
                                    isRestricted = isChannelRestricted(item.channel),
                                    onClick = { onWatchChannel(item.channel) },
                                    onFavoriteClick = { onToggleFavorite(item.channel) }
                                )
                            }
                        }
                    }
                }
            }

            1 -> {
                // Tab 1: Custom Watchlist Collections (Firestore backed)
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Custom Watchlist Collections",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Button(
                            onClick = { showCreateWatchlistDialog = true },
                            modifier = Modifier.testTag("create_watchlist_top_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlaylistAdd,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("New List")
                        }
                    }

                    if (state.watchlists.isEmpty()) {
                        EmptyLibraryPlaceholder(
                            icon = Icons.Default.PlaylistPlay,
                            title = "No Custom Collections",
                            subtitle = "Create playlists like \"Weekend Movies\", \"Live News Desk\", or \"Cricket & Sports\" synced with Firestore.",
                            actionLabel = "Create Collection",
                            onAction = { showCreateWatchlistDialog = true }
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(state.watchlists, key = { it.id }) { list ->
                                val isExpanded = expandedWatchlistId == list.id
                                val matchingChannels = collectionChannelsById[list.id].orEmpty()
                                WatchlistCard(
                                    watchlist = list,
                                    matchingItems = matchingChannels,
                                    isExpanded = isExpanded,
                                    onToggleExpand = {
                                        expandedWatchlistId = if (isExpanded) null else list.id
                                    },
                                    onPlayStream = { channel -> onWatchChannel(channel) },
                                    onRemoveStream = { channelId ->
                                        onToggleWatchlist(list.id, channelId)
                                    },
                                    onDeleteWatchlist = { pendingDeleteWatchlist = list }
                                )
                            }
                        }
                    }
                }
            }

            2 -> {
                // Tab 2: Watch History & Resume
                if (state.watchHistory.isEmpty()) {
                    EmptyLibraryPlaceholder(
                        icon = Icons.Default.History,
                        title = "No Watch History Yet",
                        subtitle = "Streams and films you start watching will appear here with your saved resume position.",
                        actionLabel = "Watch Something",
                        onAction = onExploreChannels
                    )
                } else {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Synced Watch History",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            TextButton(
                                onClick = { showClearHistoryDialog = true },
                                modifier = Modifier.testTag("clear_all_history_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteOutline,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("Clear History")
                            }
                        }

                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(state.watchHistory, key = { it.streamId }) { entry ->
                                WatchHistoryItemCard(
                                    entry = entry,
                                    onResume = {
                                        val match = state.allChannels.firstOrNull { it.channel.id == entry.streamId }?.channel
                                        if (match != null) {
                                            onResumeChannel(match, entry.positionMs)
                                        }
                                    },
                                    onDelete = { onRemoveHistoryItem(entry.streamId) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showClearHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showClearHistoryDialog = false },
            title = { Text("Clear Watch History?") },
            text = { Text("This will delete your watched progress and history across all channels.") },
            confirmButton = {
                Button(
                    onClick = {
                        onClearAllHistory()
                        showClearHistoryDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = LiveCrimson)
                ) {
                    Text("Clear All", color = PureWhite)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearHistoryDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showCreateWatchlistDialog) {
        AlertDialog(
            onDismissRequest = {
                showCreateWatchlistDialog = false
                newWatchlistName = ""
            },
            title = { Text("Create New Collection") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Enter a name for your custom watchlist:")
                    OutlinedTextField(
                        value = newWatchlistName,
                        onValueChange = { newWatchlistName = it },
                        placeholder = { Text("e.g. Weekend Thrillers") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dialog_new_watchlist_name"),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newWatchlistName.isNotBlank()) {
                            onCreateWatchlist(newWatchlistName)
                            newWatchlistName = ""
                            showCreateWatchlistDialog = false
                        }
                    },
                    modifier = Modifier.testTag("dialog_confirm_create_watchlist"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showCreateWatchlistDialog = false
                    newWatchlistName = ""
                }) {
                    Text("Cancel")
                }
            }
        )
    }

    pendingDeleteWatchlist?.let { list ->
        AlertDialog(
            onDismissRequest = { pendingDeleteWatchlist = null },
            title = { Text("Delete Watchlist?") },
            text = { Text("Remove \"${list.name}\"? Your saved streams will remain in the catalog.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteWatchlist(list.id)
                        pendingDeleteWatchlist = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = LiveCrimson)
                ) {
                    Text("Delete", color = PureWhite)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteWatchlist = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun WatchHistoryItemCard(
    entry: WatchHistoryEntity,
    onResume: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onResume)
            .testTag("history_item_${entry.streamId}"),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier.size(38.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "Resume",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(26.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entry.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val detail = buildList {
                        if (entry.seriesId.isNotBlank() && entry.episodeNumber > 0) {
                            add("S${entry.seasonNumber.coerceAtLeast(1)}:E${entry.episodeNumber}")
                        }
                        if (entry.category.isNotBlank()) add(entry.category)
                        add(entry.remainingLabel)
                    }
                    Text(
                        text = detail.joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("delete_history_${entry.streamId}")
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Remove entry",
                        tint = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { entry.progressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
            )
        }
    }
}

@Composable
private fun WatchlistCard(
    watchlist: WatchlistEntity,
    matchingItems: List<ChannelWithPrograms>,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onPlayStream: (ChannelEntity) -> Unit,
    onRemoveStream: (String) -> Unit,
    onDeleteWatchlist: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("watchlist_card_${watchlist.id}"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onToggleExpand)
                ) {
                    Text(
                        text = watchlist.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${watchlist.streamIds.size} items • Tap to ${if (isExpanded) "collapse" else "view streams"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = onDeleteWatchlist,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("delete_watchlist_${watchlist.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete Watchlist",
                        tint = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            if (isExpanded) {
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                Spacer(modifier = Modifier.height(10.dp))

                if (matchingItems.isEmpty()) {
                    Text(
                        text = "No streams added to this collection yet. Open any channel or movie card and tap Watchlist to add it.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        matchingItems.forEach { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onPlayStream(item.channel) }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = "Play",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.channel.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${item.channel.contentType.label} • ${item.channel.qualityLabel}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = { onRemoveStream(item.channel.id) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("remove_from_watchlist_${watchlist.id}_${item.channel.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Remove from collection",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyLibraryPlaceholder(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String,
    onAction: () -> Unit,
    secondaryActionLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.75f),
            modifier = Modifier.size(56.dp)
        )
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        Spacer(modifier = Modifier.height(20.dp))
        Button(
            onClick = onAction,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        ) {
            Text(actionLabel)
        }
        if (secondaryActionLabel != null && onSecondaryAction != null) {
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(onClick = onSecondaryAction) {
                Text(secondaryActionLabel)
            }
        }
    }
}
