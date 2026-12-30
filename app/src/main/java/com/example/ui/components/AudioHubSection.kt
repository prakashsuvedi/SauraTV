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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Podcasts
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ChannelEntity
import com.example.data.model.ChannelWithPrograms
import com.example.data.model.DiscoveryHelpers
import com.example.data.model.PodcastShow
import com.example.data.model.PodcastTopicCategory
import com.example.data.model.RadioCountryBucket
import com.example.data.model.RadioStyleFilter
import com.example.data.network.MegaCatalogState

enum class AudioHubMode(val label: String) {
    ALL("All Audio"),
    RADIO_FM("Radio by Country"),
    PODCASTS("Podcasts by Topic")
}

fun LazyGridScope.audioHubItems(
    columns: Int,
    adaptiveGridCols: Int,
    isWideScreen: Boolean,
    radioChannels: List<ChannelWithPrograms>,
    radioCountryBuckets: List<RadioCountryBucket>,
    podcastEpisodes: List<ChannelWithPrograms>,
    podcastTopicCounts: Map<PodcastTopicCategory, Int>,
    megaCatalog: MegaCatalogState,
    audioMode: AudioHubMode,
    onSelectAudioMode: (AudioHubMode) -> Unit,
    selectedRadioCountry: String,
    onSelectRadioCountry: (String) -> Unit,
    selectedRadioStyle: RadioStyleFilter,
    onSelectRadioStyle: (RadioStyleFilter) -> Unit,
    radioQuery: String,
    onRadioQueryChange: (String) -> Unit,
    radioDisplayLimit: Int,
    onLoadMoreRadio: () -> Unit,
    selectedPodcastTopic: PodcastTopicCategory,
    onSelectPodcastTopic: (PodcastTopicCategory) -> Unit,
    podcastQuery: String,
    onPodcastQueryChange: (String) -> Unit,
    podcastDisplayLimit: Int,
    onLoadMorePodcasts: () -> Unit,
    onWatchChannel: (ChannelEntity) -> Unit,
    onToggleFavorite: (ChannelEntity) -> Unit,
    onSearchRadio: (query: String, countryCode: String, tag: String) -> Unit,
    onSearchPodcasts: (term: String, country: String) -> Unit,
    onSelectPodcastShow: (PodcastShow) -> Unit,
    onClearSelectedPodcastShow: () -> Unit
) {
    val epCols = if (isWideScreen) 2 else 1

    val cleanRadioQuery = radioQuery.trim()
    val filteredRadios = radioChannels.filter { item ->
        val ch = item.channel
        val matchesCountry = DiscoveryHelpers.matchesRadioCountry(ch, selectedRadioCountry)
        val matchesStyle = DiscoveryHelpers.matchesRadioStyle(ch, selectedRadioStyle)
        val matchesQuery = cleanRadioQuery.isEmpty() ||
            ch.name.contains(cleanRadioQuery, ignoreCase = true) ||
            ch.countryName.contains(cleanRadioQuery, ignoreCase = true) ||
            ch.category.contains(cleanRadioQuery, ignoreCase = true) ||
            ch.language.contains(cleanRadioQuery, ignoreCase = true)
        matchesCountry && matchesStyle && matchesQuery
    }

    val cleanPodcastQuery = podcastQuery.trim()
    val filteredShows = megaCatalog.podcastShows.filter { show ->
        val matchesTopic = DiscoveryHelpers.matchesPodcastShowTopic(show, selectedPodcastTopic)
        val matchesQuery = cleanPodcastQuery.isEmpty() ||
            show.title.contains(cleanPodcastQuery, ignoreCase = true) ||
            show.author.contains(cleanPodcastQuery, ignoreCase = true) ||
            show.genre.contains(cleanPodcastQuery, ignoreCase = true)
        matchesTopic && matchesQuery
    }

    val selectedShow = megaCatalog.selectedPodcastShow
    val baseEpisodePool = if (selectedShow != null && megaCatalog.selectedPodcastEpisodes.isNotEmpty()) {
        megaCatalog.selectedPodcastEpisodes.map { ChannelWithPrograms(it.toChannelEntity(), null, null) }
    } else {
        podcastEpisodes.filter { item ->
            val ch = item.channel
            val matchesTopic = DiscoveryHelpers.matchesPodcastTopic(ch, selectedPodcastTopic)
            val matchesQuery = cleanPodcastQuery.isEmpty() ||
                ch.name.contains(cleanPodcastQuery, ignoreCase = true) ||
                ch.description.contains(cleanPodcastQuery, ignoreCase = true) ||
                ch.category.contains(cleanPodcastQuery, ignoreCase = true) ||
                ch.creatorHandle.contains(cleanPodcastQuery, ignoreCase = true)
            matchesTopic && matchesQuery
        }
    }

    // 1. Audio Hub Hero + Mode Switcher
    item(span = { GridItemSpan(columns) }, key = "audio_hub_hero") {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("audio_hub_section"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                    MaterialTheme.colorScheme.tertiary.copy(alpha = 0.10f)
                                )
                            )
                        )
                        .padding(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                            modifier = Modifier.size(46.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Headphones,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Radio FM by Country & Topic Podcasts",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${radioChannels.size} global FM stations across ${radioCountryBuckets.size} countries • ${podcastEpisodes.size} topic-curated episodes",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(AudioHubMode.entries, key = { it.name }) { mode ->
                    val countSuffix = when (mode) {
                        AudioHubMode.ALL -> ""
                        AudioHubMode.RADIO_FM -> " (${radioChannels.size})"
                        AudioHubMode.PODCASTS -> " (${podcastEpisodes.size})"
                    }
                    FilterChip(
                        selected = audioMode == mode,
                        onClick = { onSelectAudioMode(mode) },
                        label = { Text("${mode.label}$countSuffix") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.testTag("audio_mode_${mode.name.lowercase()}")
                    )
                }
            }

            if (megaCatalog.isSearchingAudio || megaCatalog.isLoadingPodcastEpisodes) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                )
            }
            megaCatalog.statusNotice?.let { notice ->
                Text(
                    text = notice,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }
    }

    // 2. LIVE RADIO & FM BY COUNTRY
    if (audioMode == AudioHubMode.ALL || audioMode == AudioHubMode.RADIO_FM) {
        item(span = { GridItemSpan(columns) }, key = "audio_radio_controls") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Radio,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "FM Radio by Country (${filteredRadios.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (audioMode == AudioHubMode.ALL && filteredRadios.size > adaptiveGridCols * 3) {
                        TextButton(onClick = { onSelectAudioMode(AudioHubMode.RADIO_FM) }) {
                            Text("See All")
                        }
                    }
                }

                // Country Chips with Flags & Live Station Counts
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item(key = "radio_country_all") {
                        FilterChip(
                            selected = selectedRadioCountry.equals("ALL", ignoreCase = true),
                            onClick = { onSelectRadioCountry("ALL") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Public,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                            },
                            label = { Text("All Countries (${radioChannels.size})") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.testTag("radio_country_all")
                        )
                    }
                    items(radioCountryBuckets, key = { "radio_country_${it.countryCode}" }) { bucket ->
                        val selected = selectedRadioCountry.equals(bucket.countryCode, ignoreCase = true)
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectRadioCountry(bucket.countryCode) },
                            label = {
                                Text("${bucket.flagEmoji} ${bucket.displayName} (${bucket.stationCount})")
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.testTag("radio_country_${bucket.countryCode}")
                        )
                    }
                }

                // Station Style / Mood Chips
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(RadioStyleFilter.entries, key = { "radio_style_${it.name}" }) { style ->
                        FilterChip(
                            selected = selectedRadioStyle == style,
                            onClick = { onSelectRadioStyle(style) },
                            label = { Text(style.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                            ),
                            modifier = Modifier.testTag("radio_style_${style.name.lowercase()}")
                        )
                    }
                }

                // Radio Quick Filter + Online Sync Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = radioQuery,
                        onValueChange = onRadioQueryChange,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("radio_search_input"),
                        placeholder = { Text("Filter FM by station name, city or language...") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                val countryParam = if (selectedRadioCountry.equals("ALL", true)) "" else selectedRadioCountry.uppercase()
                                onSearchRadio(radioQuery.trim(), countryParam, "")
                            }
                        ),
                        leadingIcon = {
                            Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    )
                    Button(
                        onClick = {
                            val countryParam = if (selectedRadioCountry.equals("ALL", true)) "" else selectedRadioCountry.uppercase()
                            val tagParam = when (selectedRadioStyle) {
                                RadioStyleFilter.ALL -> ""
                                RadioStyleFilter.BOLLYWOOD -> "bollywood"
                                RadioStyleFilter.RETRO_90S -> "90s"
                                RadioStyleFilter.NEWS_TALK -> "news"
                                RadioStyleFilter.MUSIC_HITS -> "music"
                                RadioStyleFilter.CHILL_JAZZ -> "jazz"
                                RadioStyleFilter.SPORTS -> "sport"
                                RadioStyleFilter.DEVOTIONAL -> "devotional"
                            }
                            onSearchRadio(radioQuery.trim(), countryParam, tagParam)
                        },
                        enabled = !megaCatalog.isSearchingAudio,
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("radio_search_submit"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Icon(Icons.Default.CloudSync, contentDescription = "Sync Live Radio", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        if (filteredRadios.isEmpty()) {
            item(span = { GridItemSpan(columns) }, key = "audio_radio_empty") {
                EmptyStatePanel(
                    title = "No matching FM stations",
                    subtitle = "Reset country, style, or text filter — or tap sync to fetch fresh stations online.",
                    actionLabel = "Reset Radio Filters",
                    onAction = {
                        onSelectRadioCountry("ALL")
                        onSelectRadioStyle(RadioStyleFilter.ALL)
                        onRadioQueryChange("")
                    }
                )
            }
        } else {
            val previewLimit = if (audioMode == AudioHubMode.ALL) adaptiveGridCols * 3 else radioDisplayLimit
            val shownRadios = filteredRadios.take(previewLimit)
            val radioRows = shownRadios.chunked(adaptiveGridCols)

            items(
                items = radioRows,
                key = { row -> "audio_radio_row_${row.first().channel.id}" },
                span = { GridItemSpan(columns) }
            ) { rowItems ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowItems.forEach { item ->
                        AudioStationTileCard(
                            item = item,
                            onPlay = { onWatchChannel(item.channel) },
                            onToggleFavorite = { onToggleFavorite(item.channel) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    repeat(adaptiveGridCols - rowItems.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }

            if (filteredRadios.size > shownRadios.size) {
                val remaining = filteredRadios.size - shownRadios.size
                item(span = { GridItemSpan(columns) }, key = "audio_radio_more") {
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        OutlinedButton(
                            onClick = {
                                if (audioMode == AudioHubMode.ALL) {
                                    onSelectAudioMode(AudioHubMode.RADIO_FM)
                                } else {
                                    onLoadMoreRadio()
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("radio_load_more_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                if (audioMode == AudioHubMode.ALL) {
                                    "Explore All ${filteredRadios.size} Matching Stations"
                                } else {
                                    "Show More Stations (+60 of $remaining remaining)"
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    // 3. PODCASTS BY TOPIC ("WHAT THE PODCAST IS ABOUT")
    if (audioMode == AudioHubMode.ALL || audioMode == AudioHubMode.PODCASTS) {
        item(span = { GridItemSpan(columns) }, key = "audio_podcast_controls") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Podcasts,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Podcasts by Topic (${baseEpisodePool.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (audioMode == AudioHubMode.ALL && baseEpisodePool.size > epCols * 6) {
                        TextButton(onClick = { onSelectAudioMode(AudioHubMode.PODCASTS) }) {
                            Text("See All")
                        }
                    }
                }

                // Topic Category Chips with Counts
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(PodcastTopicCategory.entries, key = { "pod_topic_${it.name}" }) { topic ->
                        val count = podcastTopicCounts[topic] ?: 0
                        FilterChip(
                            selected = selectedPodcastTopic == topic,
                            onClick = {
                                onClearSelectedPodcastShow()
                                onSelectPodcastTopic(topic)
                            },
                            label = { Text("${topic.shortLabel} ($count)") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondary,
                                selectedLabelColor = MaterialTheme.colorScheme.onSecondary
                            ),
                            modifier = Modifier.testTag("podcast_topic_${topic.name.lowercase()}")
                        )
                    }
                }

                // "What This Podcast Section Is About" Explainer Card
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .testTag("podcast_topic_summary_card"),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = selectedPodcastTopic.label,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = selectedPodcastTopic.aboutSummary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                onSearchPodcasts(selectedPodcastTopic.defaultSearchTerm, "IN")
                            },
                            enabled = !megaCatalog.isSearchingAudio,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text("Sync More", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                // Search Podcasts Input
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = podcastQuery,
                        onValueChange = onPodcastQueryChange,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("podcast_search_input"),
                        placeholder = { Text("Search podcast episodes, hosts or topics...") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                if (podcastQuery.isNotBlank()) {
                                    onSearchPodcasts(podcastQuery.trim(), "IN")
                                }
                            }
                        ),
                        leadingIcon = {
                            Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    )
                    Button(
                        onClick = {
                            val term = podcastQuery.trim().ifBlank { selectedPodcastTopic.defaultSearchTerm }
                            onSearchPodcasts(term, "IN")
                        },
                        enabled = !megaCatalog.isSearchingAudio,
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("podcast_search_submit"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary
                        )
                    ) {
                        Icon(Icons.Default.Search, contentDescription = "Search Podcasts", modifier = Modifier.size(18.dp))
                    }
                }

                if (filteredShows.isNotEmpty()) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filteredShows.take(18), key = { "pod_show_${it.id}" }) { show ->
                            val isSelected = selectedShow?.id == show.id
                            PodcastShowSquareCard(
                                show = show,
                                selected = isSelected,
                                onClick = {
                                    if (isSelected) onClearSelectedPodcastShow() else onSelectPodcastShow(show)
                                },
                                modifier = Modifier.width(156.dp)
                            )
                        }
                    }
                }

                if (selectedShow != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = selectedShow.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${selectedShow.author} • ${selectedShow.genre}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (megaCatalog.isLoadingPodcastEpisodes) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        } else {
                            TextButton(onClick = onClearSelectedPodcastShow) {
                                Text("Show All")
                            }
                        }
                    }
                }
            }
        }

        if (baseEpisodePool.isEmpty()) {
            item(span = { GridItemSpan(columns) }, key = "audio_podcast_empty") {
                EmptyStatePanel(
                    title = "No matching podcast episodes",
                    subtitle = "Reset topic or search filter to browse all 1,290+ curated episodes.",
                    actionLabel = "All Topics",
                    onAction = {
                        onClearSelectedPodcastShow()
                        onSelectPodcastTopic(PodcastTopicCategory.ALL)
                        onPodcastQueryChange("")
                    }
                )
            }
        } else {
            val previewLimit = if (audioMode == AudioHubMode.ALL) epCols * 6 else podcastDisplayLimit
            val shownEpisodes = baseEpisodePool.take(previewLimit)
            val episodeRows = shownEpisodes.chunked(epCols)

            items(
                items = episodeRows,
                key = { row -> "audio_ep_row_${row.first().channel.id}" },
                span = { GridItemSpan(columns) }
            ) { rowEpisodes ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowEpisodes.forEach { epItem ->
                        Box(modifier = Modifier.weight(1f)) {
                            PodcastEpisodeRowCard(
                                channel = epItem.channel,
                                onPlay = { onWatchChannel(epItem.channel) },
                                onToggleFavorite = { onToggleFavorite(epItem.channel) }
                            )
                        }
                    }
                    repeat(epCols - rowEpisodes.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }

            if (baseEpisodePool.size > shownEpisodes.size) {
                val remaining = baseEpisodePool.size - shownEpisodes.size
                item(span = { GridItemSpan(columns) }, key = "audio_podcast_more") {
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        OutlinedButton(
                            onClick = {
                                if (audioMode == AudioHubMode.ALL) {
                                    onSelectAudioMode(AudioHubMode.PODCASTS)
                                } else {
                                    onLoadMorePodcasts()
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("podcast_load_more_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                if (audioMode == AudioHubMode.ALL) {
                                    "Explore All ${baseEpisodePool.size} Episodes in ${selectedPodcastTopic.shortLabel}"
                                } else {
                                    "Show More Episodes (+40 of $remaining remaining)"
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AudioStationTileCard(
    item: ChannelWithPrograms,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ch = item.channel
    val countryLabel = DiscoveryHelpers.normalizeRadioCountryName(ch.countryCode, ch.countryName)
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onPlay)
            .testTag("radio_station_card_${ch.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ChannelLogoBadge(logoUrl = ch.logoUrl, channelName = ch.name, size = 44.dp)
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = if (ch.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Favorite Radio Station",
                        tint = if (ch.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                text = ch.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${ch.flagEmoji} $countryLabel • ${ch.category.ifBlank { ch.qualityLabel.ifBlank { "FM" } }}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Listen Live",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun PodcastShowSquareCard(
    show: PodcastShow,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("podcast_show_${show.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
            } else {
                MaterialTheme.colorScheme.surfaceContainer
            }
        ),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 0.75.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
        )
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ChannelLogoBadge(logoUrl = show.artworkUrl, channelName = show.title, size = 54.dp)
            Text(
                text = show.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = show.genre.ifBlank { show.author },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PodcastEpisodeRowCard(
    channel: ChannelEntity,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val resolvedTopic = DiscoveryHelpers.resolvePodcastTopic(channel)
    val topicLabel = channel.category.ifBlank { resolvedTopic.shortLabel }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onPlay)
            .testTag("podcast_episode_${channel.id}"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ChannelLogoBadge(logoUrl = channel.logoUrl, channelName = channel.name, size = 44.dp)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = channel.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = topicLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    val meta = buildList {
                        if (channel.durationLabel.isNotBlank()) add(channel.durationLabel)
                        if (channel.language.isNotBlank()) add(channel.language)
                    }.joinToString(" • ")
                    if (meta.isNotBlank()) {
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = if (channel.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = "Save episode",
                    tint = if (channel.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "Play episode",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
