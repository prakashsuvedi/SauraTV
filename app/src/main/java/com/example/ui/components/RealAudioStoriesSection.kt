package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.AudioStoriesCatalogLoader
import com.example.data.model.AudioStoryLangFilter
import com.example.data.model.AudioStoryShowDto
import com.example.data.model.ChannelEntity
import com.example.data.model.WatchHistoryEntity

private val AUDIO_STORY_MOODS = listOf(
    "ALL",
    "Mystery & Thriller",
    "Horror & Suspense",
    "Deep Sleep",
    "Classic & Novels",
    "Folklore & Drama",
    "Kids Bedtime"
)

fun LazyGridScope.realAudioStoriesItems(
    columns: Int,
    adaptiveGridCols: Int,
    shows: List<AudioStoryShowDto>,
    selectedLanguage: AudioStoryLangFilter,
    onSelectLanguage: (AudioStoryLangFilter) -> Unit,
    selectedMood: String,
    onSelectMood: (String) -> Unit,
    selectedShowId: String?,
    onSelectShowId: (String?) -> Unit,
    continueWatching: List<WatchHistoryEntity>,
    onPlayEpisodeWithQueue: (ChannelEntity, List<ChannelEntity>, Long) -> Unit,
    activeStreamId: String? = null,
    activeStreamTitle: String? = null,
    isAudioPlaying: Boolean = false,
    onTogglePlayPause: () -> Unit = {}
) {
    val progressById = continueWatching.associateBy { it.streamId }
    val selectedShow = selectedShowId?.let { id -> shows.firstOrNull { it.id == id } }
    val totalEpisodes = shows.sumOf { it.episodes.size }
    val hasActiveStoryLoaded = activeStreamId != null && shows.any { sh -> sh.episodes.any { it.id == activeStreamId } }

    if (selectedShow != null) {
        item(span = { GridItemSpan(columns) }, key = "real_audio_back_${selectedShow.id}") {
            OutlinedButton(
                onClick = { onSelectShowId(null) },
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .height(48.dp)
                    .testTag("real_audio_back_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("All Audio Story Shows")
            }
        }

        if (hasActiveStoryLoaded && activeStreamTitle != null) {
            item(span = { GridItemSpan(columns) }, key = "real_audio_now_playing_detail") {
                StoryNowPlayingControlCard(
                    title = activeStreamTitle,
                    isPlaying = isAudioPlaying,
                    onTogglePlayPause = onTogglePlayPause
                )
            }
        }

        item(span = { GridItemSpan(columns) }, key = "real_audio_show_header_${selectedShow.id}") {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AsyncImage(
                        model = selectedShow.artworkUrl,
                        contentDescription = selectedShow.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(96.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "${selectedShow.genre} • Real Human Voice",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = selectedShow.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "By ${selectedShow.author} • ${selectedShow.episodes.size} eps • Auto-next",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (selectedShow.description.isNotBlank()) {
                            Text(
                                text = selectedShow.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        items(
            items = selectedShow.episodes.mapIndexed { idx, ep -> idx to ep },
            key = { (_, ep) -> "real_ep_${ep.id}" },
            span = { GridItemSpan(columns) }
        ) { (index, ep) ->
            val isLoaded = activeStreamId == ep.id
            val isCurrentlyPlaying = isLoaded && isAudioPlaying
            val saved = progressById[ep.id]
            val hasResume = saved != null && !saved.completed && saved.positionMs >= 10_000L
            val progressFraction = if (hasResume && saved != null && saved.durationMs > 0L) {
                (saved.positionMs.toFloat() / saved.durationMs.toFloat()).coerceIn(0f, 1f)
            } else {
                0f
            }
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isLoaded) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainerLow
                ),
                border = BorderStroke(
                    width = if (isLoaded) 1.5.dp else 0.75.dp,
                    color = if (isLoaded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                )
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = ep.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = buildString {
                                    append(ep.durationLabel)
                                    if (isLoaded) {
                                        append(if (isCurrentlyPlaying) " • Playing Now" else " • Paused")
                                    }
                                    if (hasResume && saved != null) {
                                        append(" • Resume ${AudioStoriesCatalogLoader.formatDurationClock(saved.positionMs)}")
                                    }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isLoaded || hasResume) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = if (isLoaded || hasResume) FontWeight.Bold else FontWeight.Normal
                            )
                            if (ep.description.isNotBlank()) {
                                Text(
                                    text = ep.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Button(
                            onClick = {
                                if (isLoaded) {
                                    onTogglePlayPause()
                                } else {
                                    val entity = AudioStoriesCatalogLoader.toChannelEntity(selectedShow, ep)
                                    val remaining = selectedShow.episodes.drop(index + 1).map {
                                        AudioStoriesCatalogLoader.toChannelEntity(selectedShow, it)
                                    }
                                    val resumeMs = if (hasResume && saved != null) saved.positionMs else 0L
                                    onPlayEpisodeWithQueue(entity, remaining, resumeMs)
                                }
                            },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("real_audio_play_${ep.id}"),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp)
                        ) {
                            Icon(
                                imageVector = if (isCurrentlyPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = when {
                                    isCurrentlyPlaying -> "Pause"
                                    isLoaded -> "Resume"
                                    hasResume -> "Resume"
                                    else -> "Listen"
                                },
                                maxLines = 1
                            )
                        }
                    }
                    if (hasResume && progressFraction > 0f) {
                        LinearProgressIndicator(
                            progress = { progressFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(50))
                        )
                    }
                }
            }
        }
        return
    }

    item(span = { GridItemSpan(columns) }, key = "real_audio_banner") {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f))
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Headphones,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${shows.size} Real Human-Narrated Shows",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "$totalEpisodes long episodes with exact timestamp resume, lock-screen controls & auto-next.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    if (hasActiveStoryLoaded && activeStreamTitle != null) {
        item(span = { GridItemSpan(columns) }, key = "real_audio_now_playing_list") {
            StoryNowPlayingControlCard(
                title = activeStreamTitle,
                isPlaying = isAudioPlaying,
                onTogglePlayPause = onTogglePlayPause
            )
        }
    }

    val showsForLanguage = shows.filter { s ->
        selectedLanguage == AudioStoryLangFilter.ALL || s.language.equals(selectedLanguage.code, true)
    }
    val availableMoods = AUDIO_STORY_MOODS.filter { mood ->
        mood == "ALL" || showsForLanguage.any { it.genre.equals(mood, true) }
    }

    item(span = { GridItemSpan(columns) }, key = "real_audio_filters") {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(AudioStoryLangFilter.entries, key = { "ral_${it.name}" }) { lang ->
                    val count = if (lang == AudioStoryLangFilter.ALL) {
                        shows.size
                    } else {
                        shows.count { it.language.equals(lang.code, true) }
                    }
                    if (lang == AudioStoryLangFilter.ALL || count > 0) {
                        FilterChip(
                            selected = selectedLanguage == lang,
                            onClick = {
                                onSelectLanguage(lang)
                                onSelectMood("ALL")
                            },
                            label = { Text("${lang.flag} ${lang.label} ($count)") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.testTag("real_audio_lang_${lang.name.lowercase()}")
                        )
                    }
                }
            }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(availableMoods, key = { "ram_$it" }) { mood ->
                    val count = if (mood == "ALL") {
                        showsForLanguage.size
                    } else {
                        showsForLanguage.count { it.genre.equals(mood, true) }
                    }
                    FilterChip(
                        selected = selectedMood == mood,
                        onClick = { onSelectMood(mood) },
                        label = { Text(if (mood == "ALL") "All Moods ($count)" else "$mood ($count)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondary,
                            selectedLabelColor = MaterialTheme.colorScheme.onSecondary
                        )
                    )
                }
            }
        }
    }

    val filteredShows = if (selectedMood == "ALL") {
        showsForLanguage
    } else {
        showsForLanguage.filter { it.genre.equals(selectedMood, true) }
    }

    if (filteredShows.isEmpty()) {
        item(span = { GridItemSpan(columns) }, key = "real_audio_empty") {
            EmptyStatePanel(
                title = "No matching audio shows",
                subtitle = "Switch language or mood filter to see all human-narrated story shows.",
                actionLabel = "Show All Shows",
                onAction = {
                    onSelectLanguage(AudioStoryLangFilter.ALL)
                    onSelectMood("ALL")
                }
            )
        }
    } else {
        val rows = filteredShows.chunked(adaptiveGridCols)
        items(
            items = rows,
            key = { row -> "real_show_row_${selectedLanguage.code}_${selectedMood}_${row.joinToString("_") { it.id }}" },
            span = { GridItemSpan(columns) }
        ) { rowShows ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                rowShows.forEach { show ->
                    val resumingCount = show.episodes.count { ep ->
                        val p = progressById[ep.id]
                        p != null && !p.completed && p.positionMs >= 10_000L
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        RealAudioShowCard(
                            show = show,
                            resumingCount = resumingCount,
                            onClick = { onSelectShowId(show.id) }
                        )
                    }
                }
                repeat(adaptiveGridCols - rowShows.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun StoryNowPlayingControlCard(
    title: String,
    isPlaying: Boolean,
    onTogglePlayPause: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .testTag("story_section_now_playing_card"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (isPlaying) "NOW PLAYING STORY" else "PAUSED STORY",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Button(
                onClick = onTogglePlayPause,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("story_section_pause_button"),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 14.dp)
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (isPlaying) "Pause story" else "Resume story",
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(if (isPlaying) "Pause" else "Resume", maxLines = 1)
            }
        }
    }
}

@Composable
private fun RealAudioShowCard(
    show: AudioStoryShowDto,
    resumingCount: Int,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("real_audio_show_${show.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column {
            Box(modifier = Modifier.fillMaxWidth()) {
                AsyncImage(
                    model = show.artworkUrl,
                    contentDescription = show.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (resumingCount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.scrim.copy(alpha = 0.72f),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp)
                ) {
                    Text(
                        text = if (resumingCount > 0) {
                            "$resumingCount Resuming"
                        } else {
                            show.episodes.firstOrNull()?.durationLabel ?: "${show.episodes.size} eps"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (resumingCount > 0) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.surface,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = show.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${show.genre} • ${show.episodes.size} eps",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = show.author,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
