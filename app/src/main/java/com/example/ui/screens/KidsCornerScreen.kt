package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.ChannelEntity
import com.example.data.model.ChannelWithPrograms
import com.example.data.model.ContentSourceType
import com.example.data.model.StoryAudience
import com.example.data.model.StoryCatalog
import com.example.data.model.StoryEntry
import com.example.data.model.StoryLanguage
import com.example.ui.components.StoryCardTile
import com.example.ui.components.StoryReaderDialog
import com.example.ui.theme.PureWhite
import com.example.ui.theme.WarningAmber
import com.example.ui.viewmodel.OttMainUiState

private enum class KidsCornerTab(val label: String, val icon: ImageVector) {
    NIGHT_STORIES("Night Stories", Icons.Filled.AutoStories),
    CARTOONS("Cartoons", Icons.Filled.VideoLibrary),
    SAFE_TV("Safe TV", Icons.Filled.LiveTv)
}

/**
 * PIN-protected, ad-free Kids Corner sanctuary compliant with Google Play Families guidance:
 * - Zero ads, zero external browser links, zero Admin/Settings/Search-the-web entry points
 * - Only curated KIDS-rated stories (Nepali, Hindi, English) + G/TV-Y/TV-Y7 verified streams
 * - Hardware Back press blocked; exiting requires the parent's 4-digit PIN
 */
@Composable
fun KidsCornerScreen(
    state: OttMainUiState,
    onWatchSafeChannel: (ChannelEntity) -> Unit,
    onToggleFavoriteStory: (String) -> Unit,
    onStartNightWindDown: (Int) -> Unit,
    onRequestExitKidsCorner: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Prevent exiting Kids Corner via system Back button without parent PIN
    BackHandler(enabled = true) {
        onRequestExitKidsCorner()
    }

    var activeTab by rememberSaveable { mutableStateOf(KidsCornerTab.NIGHT_STORIES) }
    var selectedLanguage by rememberSaveable { mutableStateOf(StoryLanguage.ALL) }
    var activeStory by remember { mutableStateOf<StoryEntry?>(null) }
    var autoStartStoryAudio by remember { mutableStateOf(false) }

    val safeKidsStories = remember(selectedLanguage) {
        StoryCatalog.allStories.filter { story ->
            story.audience == StoryAudience.KIDS &&
                (selectedLanguage == StoryLanguage.ALL || story.language == selectedLanguage)
        }
    }
    val featuredBedtimeStory = remember(safeKidsStories) {
        safeKidsStories.firstOrNull { it.isFeaturedNight } ?: safeKidsStories.firstOrNull()
    }
    val safeCartoons = remember(state.kidsSafeChannels) {
        state.kidsSafeChannels.filter { it.channel.contentType != ContentSourceType.LIVE_TV }
    }
    val safeLiveTv = remember(state.kidsSafeChannels) {
        state.kidsSafeChannels.filter { it.channel.contentType == ContentSourceType.LIVE_TV }
    }

    val nightGradient = Brush.verticalGradient(
        colors = listOf(
            Color(0xFF0E1433),
            Color(0xFF151E4A),
            Color(0xFF0B1026)
        )
    )

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        containerColor = Color(0xFF0B1026),
        modifier = modifier
            .fillMaxSize()
            .background(nightGradient)
    ) { _ ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(nightGradient)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Kid-Friendly Header with Parent Exit PIN lock
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF28346E)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ChildCare,
                                contentDescription = "Kids Corner",
                                tint = WarningAmber,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Kids Corner",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = PureWhite
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.VerifiedUser,
                                    contentDescription = null,
                                    tint = Color(0xFF69F0AE),
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "Ad-Free • Safe Mode Locked • Default PIN: 1234",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFCBD5F5)
                                )
                            }
                        }
                    }

                    Surface(
                        onClick = onRequestExitKidsCorner,
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF28346E),
                        border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("kids_corner_exit_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = "Parent PIN required to exit",
                                tint = WarningAmber,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Parent Exit",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = PureWhite
                            )
                        }
                    }
                }

                // 3 Large Rounded Kids-Only Navigation Tabs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KidsCornerTab.entries.forEach { tab ->
                        val selected = activeTab == tab
                        Surface(
                            onClick = { activeTab = tab },
                            shape = RoundedCornerShape(18.dp),
                            color = if (selected) Color(0xFF4B6BFF) else Color(0xFF1C2656),
                            border = BorderStroke(
                                1.dp,
                                if (selected) Color(0xFF9BB0FF) else Color(0xFF334284)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("kids_tab_${tab.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.label,
                                    tint = PureWhite,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = PureWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                BoxWithConstraints(modifier = Modifier.weight(1f)) {
                    val cols = if (maxWidth >= 820.dp) 3 else if (maxWidth >= 560.dp) 2 else 1

                    when (activeTab) {
                        KidsCornerTab.NIGHT_STORIES -> {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(cols),
                                contentPadding = PaddingValues(16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                if (featuredBedtimeStory != null) {
                                    item(span = { GridItemSpan(cols) }) {
                                        BedtimeSpotlightBanner(
                                            story = featuredBedtimeStory,
                                            sleepTimerPresetMinutes = state.sleepTimerPresetMinutes,
                                            onStartReading = {
                                                autoStartStoryAudio = false
                                                activeStory = featuredBedtimeStory
                                            },
                                            onListenAudio = {
                                                autoStartStoryAudio = true
                                                activeStory = featuredBedtimeStory
                                            },
                                            onStartWindDown = onStartNightWindDown
                                        )
                                    }
                                }

                                item(span = { GridItemSpan(cols) }) {
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(StoryLanguage.entries, key = { it.name }) { lang ->
                                            FilterChip(
                                                selected = selectedLanguage == lang,
                                                onClick = { selectedLanguage = lang },
                                                label = { Text("${lang.flagEmoji} ${lang.shortLabel}") },
                                                modifier = Modifier.testTag("kids_story_lang_${lang.name.lowercase()}")
                                            )
                                        }
                                    }
                                }

                                items(safeKidsStories, key = { "kids_story_${it.id}" }) { story ->
                                    StoryCardTile(
                                        story = story,
                                        isFavorite = story.id in state.preferences.favoriteStoryIds,
                                        onRead = {
                                            autoStartStoryAudio = false
                                            activeStory = story
                                        },
                                        onListen = {
                                            autoStartStoryAudio = true
                                            activeStory = story
                                        },
                                        onToggleFavorite = { onToggleFavoriteStory(story.id) },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }

                        KidsCornerTab.CARTOONS -> {
                            val combinedCartoons = remember(safeCartoons) {
                                val map = LinkedHashMap<String, ChannelWithPrograms>()
                                com.example.data.model.ClassicDisneyCatalog.allClassics.forEach { map[it.channel.id] = it }
                                safeCartoons.forEach { map.putIfAbsent(it.channel.id, it) }
                                map.values.toList()
                            }
                            KidsSafeMediaGrid(
                                items = combinedCartoons,
                                columns = if (maxWidth >= 820.dp) 3 else 2,
                                emptyTitle = "No safe cartoons cached yet",
                                emptySubtitle = "Connect briefly on the main screen to sync verified G-rated cartoons.",
                                headerNote = "Includes 12 free public-domain early Walt Disney classics (1927–1956, via Internet Archive). Modern Disney+ movies require a paid subscription. Default Kids Exit PIN: 1234.",
                                onPlay = onWatchSafeChannel
                            )
                        }

                        KidsCornerTab.SAFE_TV -> {
                            KidsSafeMediaGrid(
                                items = safeLiveTv,
                                columns = if (maxWidth >= 820.dp) 3 else 2,
                                emptyTitle = "No safe live TV channels ready",
                                emptySubtitle = "Only verified G / TV-Y / Kids & Education channels appear here.",
                                onPlay = onWatchSafeChannel
                            )
                        }
                    }
                }
            }
        }
    }

    activeStory?.let { story ->
        StoryReaderDialog(
            story = story,
            autoStartAudio = autoStartStoryAudio,
            isFavorite = story.id in state.preferences.favoriteStoryIds,
            onToggleFavorite = { onToggleFavoriteStory(story.id) },
            onDismiss = { activeStory = null }
        )
    }
}

@Composable
private fun BedtimeSpotlightBanner(
    story: StoryEntry,
    sleepTimerPresetMinutes: Int?,
    onStartReading: () -> Unit,
    onListenAudio: () -> Unit,
    onStartWindDown: (Int) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color(0xFF1E295E),
        border = BorderStroke(1.dp, Color(0xFF6B85FF).copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Bedtime,
                    contentDescription = null,
                    tint = WarningAmber,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = "Tonight's Safe Bedtime Story • ${story.language.flagEmoji} ${story.language.shortLabel}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = WarningAmber
                )
            }
            Text(
                text = story.title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = PureWhite
            )
            Text(
                text = story.subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFD3DCFA),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onListenAudio,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4B6BFF)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("kids_listen_bedtime_button")
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Listen Aloud")
                }
                OutlinedButton(
                    onClick = onStartReading,
                    border = BorderStroke(1.dp, Color(0xFF9BB0FF)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text("Read Story", color = PureWhite)
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Sleep timer:",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFFCBD5F5)
                )
                listOf(15, 30).forEach { mins ->
                    val active = sleepTimerPresetMinutes == mins
                    FilterChip(
                        selected = active,
                        onClick = { onStartWindDown(mins) },
                        label = { Text("${mins}m") },
                        modifier = Modifier.testTag("kids_sleep_timer_$mins")
                    )
                }
            }
        }
    }
}

@Composable
private fun KidsSafeMediaGrid(
    items: List<ChannelWithPrograms>,
    columns: Int,
    emptyTitle: String,
    emptySubtitle: String,
    headerNote: String? = null,
    onPlay: (ChannelEntity) -> Unit
) {
    if (items.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.ChildCare,
                    contentDescription = null,
                    tint = WarningAmber,
                    modifier = Modifier.size(48.dp)
                )
                Text(
                    text = emptyTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = PureWhite
                )
                Text(
                    text = emptySubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFCBD5F5)
                )
            }
        }
        return
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        if (!headerNote.isNullOrBlank()) {
            item(span = { GridItemSpan(columns) }) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF1F2B66),
                    border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = headerNote,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFDCE5FF),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }
        }
        items(items, key = { "kids_media_${it.channel.id}" }) { entry ->
            val ch = entry.channel
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1A2352)),
                border = BorderStroke(1.dp, Color(0xFF3A4B94)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { onPlay(ch) }
                    .testTag("kids_media_card_${ch.id}")
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .background(Color(0xFF28346E)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (ch.logoUrl.isNotBlank()) {
                            AsyncImage(
                                model = ch.logoUrl,
                                contentDescription = ch.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = ch.name,
                                tint = WarningAmber,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = ch.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${ch.flagEmoji} ${ch.language.ifBlank { ch.category }} • ${ch.maturityRating}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF9BB0FF),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
