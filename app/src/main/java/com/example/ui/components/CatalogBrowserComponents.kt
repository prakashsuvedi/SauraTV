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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ChannelWithPrograms
import com.example.data.model.CinemaIndustryFilter
import com.example.data.model.CinemaMoodFilter
import com.example.data.model.CountryInfo
import com.example.data.model.DecadeEraFilter
import com.example.data.model.DiscoveryHelpers
import com.example.data.model.LiveTvPrimaryGenre
import com.example.data.model.LiveTvSourceFilter
import com.example.player.StreamUrlUtils
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.PureWhite
import com.example.ui.theme.VerifiedEmerald
import com.example.ui.theme.WarningAmber
import com.example.ui.viewmodel.CatalogSortOption
import java.text.NumberFormat
import java.util.Locale

@Composable
fun LiveTvDirectoryControlBar(
    totalDirectoryCount: Int,
    filteredCount: Int,
    indexedFastCount: Int,
    isIndexingFast: Boolean,
    fastStatusMessage: String?,
    selectedCategory: String,
    categoryCounts: Map<String, Int>,
    selectedSourceFilter: LiveTvSourceFilter,
    searchQuery: String,
    countries: List<CountryInfo>,
    selectedCountryCode: String,
    selectedCountry: CountryInfo?,
    channelCountsByCountry: Map<String, Int>,
    isSyncingCountry: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onSelectCategory: (String) -> Unit,
    onSelectSourceFilter: (LiveTvSourceFilter) -> Unit,
    onSelectCountry: (String) -> Unit,
    onSyncCountry: (CountryInfo) -> Unit,
    onSyncFastDirectory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val formatter = NumberFormat.getIntegerInstance(Locale.US)
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Directory Banner: LyngSat + FAST unified scale + sync action
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = LiveCrimson.copy(alpha = 0.16f),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.LiveTv,
                                    contentDescription = "Live TV Directory",
                                    tint = LiveCrimson,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = "${formatter.format(totalDirectoryCount)} LyngSat & FAST Channels",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${formatter.format(filteredCount)} matching • ${
                                    if (indexedFastCount > 0) "${formatter.format(indexedFastCount)} live FAST synced" else "Tap Sync FAST for full M3U directory"
                                }",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = onSyncFastDirectory,
                        enabled = !isIndexingFast,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("live_tv_sync_fast_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudSync,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isIndexingFast) "Syncing" else if (indexedFastCount > 0) "FAST Ready" else "Sync FAST",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
                if (isIndexingFast) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                if (!fastStatusMessage.isNullOrBlank()) {
                    Text(
                        text = fastStatusMessage,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Inline Live TV Search Bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = {
                Text(
                    "Search News, Sports, Entertainment or channel name...",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            leadingIcon = {
                Icon(imageVector = Icons.Default.Search, contentDescription = "Search Live TV")
            },
            trailingIcon = {
                if (searchQuery.isNotBlank()) {
                    IconButton(
                        onClick = { onSearchQueryChange("") },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("live_tv_clear_search_button")
                    ) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("live_tv_search_input")
        )

        // Primary Broadcast Genre Chips (News, Sports, Entertainment prioritized)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(LiveTvPrimaryGenre.entries, key = { it.name }) { genre ->
                val isSelected = selectedCategory.equals(genre.matchCategory, ignoreCase = true)
                val count = categoryCounts[genre.matchCategory]
                val label = if (count != null && count > 0) {
                    "${genre.label} (${formatter.format(count)})"
                } else {
                    genre.label
                }
                FilterChip(
                    selected = isSelected,
                    onClick = { onSelectCategory(genre.matchCategory) },
                    label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.testTag("live_tv_genre_${genre.name.lowercase()}")
                )
            }
        }

        // Broadcast Source Filter Strip (All, LyngSat Verified, FAST Streams)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(LiveTvSourceFilter.entries, key = { it.name }) { source ->
                FilterChip(
                    selected = selectedSourceFilter == source,
                    onClick = { onSelectSourceFilter(source) },
                    label = { Text(source.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.secondary,
                        selectedLabelColor = MaterialTheme.colorScheme.onSecondary
                    ),
                    modifier = Modifier.testTag("live_tv_source_${source.name.lowercase()}")
                )
            }
        }

        // Countries header + Country Rail
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Broadcast Countries",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (selectedCountry != null) {
                OutlinedButton(
                    onClick = { onSyncCountry(selectedCountry) },
                    enabled = !isSyncingCountry,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("sync_selected_country_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.CloudSync,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Sync ${selectedCountry.code}", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
        CountrySelectorRail(
            countries = countries,
            selectedCode = selectedCountryCode,
            channelCounts = channelCountsByCountry,
            onSelectCountry = onSelectCountry
        )
    }
}

@Composable
fun LiveTvGridCard(
    item: ChannelWithPrograms,
    isRestricted: Boolean,
    onClick: () -> Unit,
    onFavoriteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val channel = item.channel
    val isLyngsat = DiscoveryHelpers.isLyngsatChannel(channel)
    val sourceBadge = if (isLyngsat) "LyngSat" else "FAST"
    val now = System.currentTimeMillis()
    val progress = item.progressFraction(now)

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("live_grid_card_${channel.id}"),
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.62f))
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(MidnightNavy)
            ) {
                LiveBroadcastLogoStage(
                    logoUrl = channel.logoUrl,
                    channelName = channel.name,
                    fallbackRes = genreBackdropRes(channel),
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(listOf(Color(0x26000000), Color(0xCC07080F)))
                        )
                )

                // Top-left LIVE + Quality pill
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = LiveCrimson
                    ) {
                        Text(
                            text = "LIVE",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = PureWhite,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                    if (channel.qualityLabel.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.Black.copy(alpha = 0.62f)
                        ) {
                            Text(
                                text = channel.qualityLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = PureWhite,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                // Top-right Bookmark / Favorite toggle (48dp touch target)
                IconButton(
                    onClick = onFavoriteClick,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .minimumInteractiveComponentSize()
                        .testTag("live_grid_fav_${channel.id}")
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.56f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (channel.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = if (channel.isFavorite) "Remove from favorites" else "Add to favorites",
                            tint = if (channel.isFavorite) MaterialTheme.colorScheme.primary else PureWhite,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // Bottom-left Source & Flag badge
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isLyngsat) VerifiedEmerald.copy(alpha = 0.9f) else MaterialTheme.colorScheme.secondary.copy(alpha = 0.92f),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp)
                ) {
                    Text(
                        text = "${channel.flagEmoji} $sourceBadge",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }

                if (isRestricted) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "Locked by parental control",
                        tint = WarningAmber,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp)
                            .size(16.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = channel.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val metaLine = buildList {
                    add(channel.category)
                    if (channel.countryName.isNotBlank()) add(channel.countryName)
                }.joinToString(" • ")
                Text(
                    text = metaLine,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (item.currentProgram != null) {
                    Text(
                        text = "On Now: ${item.currentProgram.title}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.5.dp)
                            .clip(RoundedCornerShape(2.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun VodBrowserControlPanel(
    genres: List<String>,
    selectedGenre: String,
    selectedIndustry: CinemaIndustryFilter,
    selectedMood: CinemaMoodFilter,
    selectedMultiEras: Set<DecadeEraFilter>,
    selectedFallbackEra: DecadeEraFilter,
    hdOnlyVodFilter: Boolean,
    vodSortOption: CatalogSortOption,
    isGridView: Boolean,
    isVodSection: Boolean,
    onSelectIndustry: (CinemaIndustryFilter) -> Unit,
    onSelectMood: (CinemaMoodFilter) -> Unit,
    onToggleMultiEra: (DecadeEraFilter) -> Unit,
    onSelectGenre: (String) -> Unit,
    onToggleHdOnlyVod: (Boolean) -> Unit,
    onSelectVodSort: (CatalogSortOption) -> Unit,
    onToggleLayoutMode: () -> Unit,
    onEditGenres: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (isVodSection) {
            // 1. Cinema Industry Focus (All Cinema, Hindi Cinema, Hollywood & Global)
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(CinemaIndustryFilter.entries, key = { it.name }) { industry ->
                    FilterChip(
                        selected = selectedIndustry == industry,
                        onClick = { onSelectIndustry(industry) },
                        leadingIcon = if (selectedIndustry == industry) {
                            {
                                Icon(
                                    imageVector = Icons.Default.Movie,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        } else null,
                        label = { Text(industry.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.testTag("vod_industry_${industry.name.lowercase()}")
                    )
                }
            }

            // 2. Mood-Based Filters for Hindi & Hollywood Cinema
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(CinemaMoodFilter.entries, key = { it.name }) { mood ->
                    FilterChip(
                        selected = selectedMood == mood,
                        onClick = { onSelectMood(mood) },
                        leadingIcon = if (mood != CinemaMoodFilter.ALL) {
                            {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        } else null,
                        label = { Text(mood.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondary,
                            selectedLabelColor = MaterialTheme.colorScheme.onSecondary
                        ),
                        modifier = Modifier.testTag("vod_mood_${mood.name.lowercase()}")
                    )
                }
            }
            if (selectedMood != CinemaMoodFilter.ALL) {
                Text(
                    text = "${selectedMood.label}: ${selectedMood.subtitle}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }

        // 3. Multi-Era Selection (90s, 2000s, Classic, Modern Hits - multi-select in Movies)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(DecadeEraFilter.entries, key = { "sec_era_${it.name}" }) { era ->
                val isSelected = if (isVodSection) {
                    if (era == DecadeEraFilter.ALL) {
                        selectedMultiEras.isEmpty() && selectedFallbackEra == DecadeEraFilter.ALL
                    } else {
                        era in selectedMultiEras || (selectedMultiEras.isEmpty() && selectedFallbackEra == era)
                    }
                } else {
                    selectedFallbackEra == era
                }
                FilterChip(
                    selected = isSelected,
                    onClick = { onToggleMultiEra(era) },
                    leadingIcon = if (isSelected && era != DecadeEraFilter.ALL) {
                        {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    } else if (era != DecadeEraFilter.ALL) {
                        {
                            Icon(
                                imageVector = Icons.Default.History,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    } else null,
                    label = { Text(era.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.tertiary,
                        selectedLabelColor = MaterialTheme.colorScheme.onTertiary
                    ),
                    modifier = Modifier.testTag("section_era_filter_${era.name.lowercase()}")
                )
            }
        }

        // 4. Genres Row
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(genres) { genre ->
                val selected = selectedGenre.equals(genre, ignoreCase = true)
                FilterChip(
                    selected = selected,
                    onClick = { onSelectGenre(genre) },
                    label = { Text(genre) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.testTag("genre_filter_${genre.lowercase()}")
                )
            }
        }

        // 5. Multi-Era Sorting, Quality & Grid/List Toggle Row
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            item {
                FilterChip(
                    selected = hdOnlyVodFilter,
                    onClick = { onToggleHdOnlyVod(!hdOnlyVodFilter) },
                    label = { Text("Best HD Only") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.HighQuality,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.secondary,
                        selectedLabelColor = MaterialTheme.colorScheme.onSecondary
                    ),
                    modifier = Modifier.testTag("vod_hd_only_chip")
                )
            }
            items(CatalogSortOption.entries, key = { it.name }) { sort ->
                FilterChip(
                    selected = vodSortOption == sort,
                    onClick = { onSelectVodSort(sort) },
                    label = { Text(sort.label) },
                    modifier = Modifier.testTag("vod_sort_${sort.name.lowercase()}")
                )
            }
            item {
                OutlinedButton(
                    onClick = onToggleLayoutMode,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("vod_layout_toggle_button")
                ) {
                    Icon(
                        imageVector = if (isGridView) Icons.Default.ViewAgenda else Icons.Default.GridView,
                        contentDescription = if (isGridView) "Switch to list view" else "Switch to grid view",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (isGridView) "List" else "Grid", style = MaterialTheme.typography.labelLarge)
                }
            }
            item {
                OutlinedButton(
                    onClick = onEditGenres,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("vod_edit_genres_button")
                ) {
                    Text("Edit Genres", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
fun VodCatalogGridCard(
    item: ChannelWithPrograms,
    isRestricted: Boolean,
    onClick: () -> Unit,
    onFavoriteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ch = item.channel
    val yearSuffix = if (ch.releaseYear > 0) " • ${ch.releaseYear}" else ""
    val primaryGenre = ch.displayGenres.firstOrNull { !it.equals("Movies", true) } ?: ch.category
    val langBadge = when {
        ch.language.contains("Hindi", ignoreCase = true) || ch.countryCode.equals("in", ignoreCase = true) -> "Hindi"
        ch.language.isNotBlank() && !ch.language.equals("Global", ignoreCase = true) -> ch.language
        else -> ch.qualityLabel.ifBlank { "HD" }
    }
    val ratingChip = if (ch.imdbRating > 0f) {
        String.format(Locale.US, "%.1f", ch.imdbRating)
    } else {
        ch.formattedRating
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("vod_grid_card_${ch.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.32f))
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(2f / 3f)
                    .background(MidnightNavy)
            ) {
                ChannelMediaArtwork(
                    logoUrl = ch.logoUrl,
                    streamUrl = ch.streamUrl,
                    fallbackRes = genreBackdropRes(ch),
                    contentDescription = ch.name,
                    aspectClass = MediaAspectClass.POSTER_2_3,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(listOf(Color(0x1F000000), Color(0xCC07080F)))
                        )
                )
                StarRatingPill(
                    rating = ratingChip,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                )
                IconButton(
                    onClick = onFavoriteClick,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .minimumInteractiveComponentSize()
                        .testTag("vod_grid_bookmark_${ch.id}")
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.56f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (ch.isFavorite) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = if (ch.isFavorite) "Remove from Watchlist" else "Add to Watchlist",
                            tint = if (ch.isFavorite) MaterialTheme.colorScheme.primary else PureWhite,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.Black.copy(alpha = 0.65f),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp)
                ) {
                    Text(
                        text = langBadge,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
                if (isRestricted) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "Locked by parental control",
                        tint = WarningAmber,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp)
                            .size(16.dp)
                    )
                }
            }
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = ch.name,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$primaryGenre$yearSuffix",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun LiveSportsGridCard(
    item: ChannelWithPrograms,
    isRestricted: Boolean,
    isReminded: Boolean,
    onWatchLive: () -> Unit,
    onFavoriteClick: () -> Unit,
    onToggleReminder: () -> Unit,
    modifier: Modifier = Modifier
) {
    val channel = item.channel
    val isPortal = StreamUrlUtils.isLivePortalUrl(channel.streamUrl)
    val badgeText = if (isPortal) "PORTAL" else "LIVE"

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onWatchLive)
            .testTag("sports_grid_card_${channel.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.34f))
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(MidnightNavy)
            ) {
                LiveBroadcastLogoStage(
                    logoUrl = channel.logoUrl,
                    channelName = channel.name,
                    fallbackRes = genreBackdropRes(channel),
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(listOf(Color(0x22000000), Color(0xCE07080F)))
                        )
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isPortal) MaterialTheme.colorScheme.secondary else LiveCrimson,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (isPortal) {
                            Icon(
                                imageVector = Icons.Default.OpenInNew,
                                contentDescription = null,
                                tint = PureWhite,
                                modifier = Modifier.size(10.dp)
                            )
                        }
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = PureWhite
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onToggleReminder,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("sports_grid_remind_${channel.id}")
                    ) {
                        Icon(
                            imageVector = if (isReminded) Icons.Default.NotificationsActive else Icons.Default.NotificationsNone,
                            contentDescription = if (isReminded) "Cancel match reminder" else "Remind me for match",
                            tint = if (isReminded) MaterialTheme.colorScheme.primary else PureWhite,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    IconButton(
                        onClick = onFavoriteClick,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("sports_grid_fav_${channel.id}")
                    ) {
                        Icon(
                            imageVector = if (channel.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Favorite sports channel",
                            tint = if (channel.isFavorite) MaterialTheme.colorScheme.primary else PureWhite,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.Black.copy(alpha = 0.65f),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp)
                ) {
                    Text(
                        text = "${channel.flagEmoji} ${channel.qualityLabel.ifBlank { "HD" }}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
                if (isRestricted) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "Locked",
                        tint = WarningAmber,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp)
                            .size(16.dp)
                    )
                }
            }
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = channel.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.currentProgram?.title?.takeIf { it.isNotBlank() }
                        ?: "${channel.category} • ${channel.countryName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
