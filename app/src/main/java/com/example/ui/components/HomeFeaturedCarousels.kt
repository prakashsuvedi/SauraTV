package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SportsCricket
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import com.example.ui.theme.VerifiedEmerald
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ChannelEntity
import com.example.data.model.ChannelWithPrograms
import com.example.data.model.CuratedMovieEntry
import com.example.data.model.SeriesGroup
import java.util.Locale

private val DeepBackdropStart = Color(0xFF15192B)
private val DeepBackdropEnd = Color(0xFF0A0D18)

@Composable
fun HomeLoadingSkeletonSection(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "home_skeleton_pulse")
    val alpha by transition.animateFloat(
        initialValue = 0.28f,
        targetValue = 0.62f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850),
            repeatMode = RepeatMode.Reverse
        ),
        label = "skeleton_alpha"
    )
    val shimmerColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = alpha)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_loading_skeleton"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero skeleton
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(232.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(shimmerColor)
        )
        // Row header skeleton
        Box(
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .width(196.dp)
                .height(18.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(shimmerColor)
        )
        // Horizontal poster row skeleton
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            repeat(3) {
                Column(
                    modifier = Modifier.width(142.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(2f / 3f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(shimmerColor)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.85f)
                            .height(12.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(shimmerColor)
                    )
                }
            }
        }
    }
}

@Composable
internal fun FeaturedCarouselHeader(
    title: String,
    subtitle: String? = null,
    actionLabel: String,
    onActionClick: () -> Unit,
    actionTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(20.dp)
                    .clip(RoundedCornerShape(50))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.secondary,
                                MaterialTheme.colorScheme.primary
                            )
                        )
                    )
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        TextButton(
            onClick = onActionClick,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag(actionTag),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
fun HomeTop10RankedRail(
    items: List<ChannelWithPrograms>,
    onCardClick: (ChannelWithPrograms) -> Unit,
    onSeeAllClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val top10 = remember(items) { items.take(10) }
    if (top10.isEmpty()) return

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_top10_ranked_section"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        FeaturedCarouselHeader(
            title = "Top 10 on SauraTV Today",
            subtitle = "Highest-rated free movies & series right now",
            actionLabel = "All",
            onActionClick = onSeeAllClick,
            actionTag = "see_all_top10_ranked"
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(
                items = top10.mapIndexed { idx, entry -> (idx + 1) to entry },
                key = { (rank, entry) -> "top10_${rank}_${entry.channel.id}" }
            ) { (rank, item) ->
                val ch = item.channel
                val score = if (ch.imdbRating > 0f) {
                    String.format(Locale.US, "%.1f", ch.imdbRating)
                } else ch.formattedRating

                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .clickable { onCardClick(item) }
                        .testTag("top10_card_${ch.id}")
                ) {
                    // Dedicated non-overlapping rank numeral gutter
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .width(if (rank >= 10) 48.dp else 30.dp)
                            .height(114.dp)
                    ) {
                        Text(
                            text = rank.toString(),
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontSize = if (rank >= 10) 42.sp else 54.sp,
                                lineHeight = 54.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = (-2.5).sp
                            ),
                            color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.72f),
                            maxLines = 1
                        )
                        Text(
                            text = rank.toString(),
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontSize = if (rank >= 10) 42.sp else 54.sp,
                                lineHeight = 54.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = (-2.5).sp,
                                drawStyle = Stroke(width = 3.2f)
                            ),
                            color = if (rank <= 3) MaterialTheme.colorScheme.primary.copy(alpha = 0.92f)
                            else Color(0xFFB3C1D6),
                            maxLines = 1
                        )
                    }

                    // Native 16:9 widescreen card + crisp metadata footer (zero overlap or sliced text)
                    Column(
                        modifier = Modifier.width(204.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, Color(0x28FFFFFF)),
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                if (ch.logoUrl.isNotBlank()) {
                                    ChannelMediaArtwork(
                                        logoUrl = ch.logoUrl,
                                        streamUrl = ch.streamUrl,
                                        fallbackRes = genreBackdropRes(ch),
                                        contentDescription = "$rank. ${ch.name}",
                                        aspectClass = MediaAspectClass.WIDESCREEN_16_9,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.verticalGradient(
                                                    listOf(Color(0xFF161F30), Color(0xFF090D15))
                                                )
                                            )
                                            .padding(10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = ch.name,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                0.0f to Color.Transparent,
                                                0.62f to Color.Transparent,
                                                1.0f to Color(0x8806080F)
                                            )
                                        )
                                )
                                if (ch.qualityLabel.isNotBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(5.dp),
                                        color = Color.Black.copy(alpha = 0.72f),
                                        border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.22f)),
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(6.dp)
                                    ) {
                                        Text(
                                            text = ch.qualityLabel.take(6),
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = ch.name,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "★ $score",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = VerifiedEmerald
                                )
                                val meta = buildList {
                                    if (ch.releaseYear > 0) add(ch.releaseYear.toString())
                                    if (ch.language.isNotBlank()) add(ch.language)
                                    else if (ch.category.isNotBlank()) add(ch.category)
                                }.joinToString(" • ")
                                if (meta.isNotBlank()) {
                                    Text(
                                        text = meta,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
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
fun HomeTopRatedTrendingCarousel(
    items: List<ChannelWithPrograms>,
    isChannelRestricted: (ChannelEntity) -> Boolean,
    onCardClick: (ChannelWithPrograms) -> Unit,
    onFavoriteClick: (ChannelEntity) -> Unit,
    onSeeAllClick: (List<ChannelWithPrograms>) -> Unit,
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) return
    var selectedLang by remember { mutableStateOf("ALL") }
    val listState = rememberLazyListState()

    val filteredItems = remember(items, selectedLang) {
        when (selectedLang) {
            "NP" -> items.filter {
                val ch = it.channel
                ch.countryCode.equals("np", true) ||
                    ch.language.contains("Nepali", true) ||
                    ch.genresCsv.contains("Nepali", true) ||
                    ch.name.contains("Nepali", true)
            }
            "HI" -> items.filter {
                val ch = it.channel
                ch.countryCode.equals("in", true) ||
                    ch.language.contains("Hindi", true) ||
                    ch.genresCsv.contains("Hindi", true) ||
                    ch.genresCsv.contains("Bollywood", true)
            }
            "EN" -> items.filter {
                val ch = it.channel
                ch.language.contains("English", true) ||
                    ch.countryCode.lowercase() in setOf("us", "gb", "ca", "au") ||
                    ch.genresCsv.contains("Hollywood", true)
            }
            else -> items
        }.ifEmpty { items }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_top_rated_trending_section"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FeaturedCarouselHeader(
            title = "Free to Watch Now • Top Rated",
            subtitle = "Playable in-app • Nepali, Hindi & English (clips filtered)",
            actionLabel = "See all",
            onActionClick = { onSeeAllClick(filteredItems) },
            actionTag = "see_all_top_rated_trending"
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val langTabs = listOf(
                "ALL" to "All (${items.size})",
                "NP" to "Nepali",
                "HI" to "Hindi",
                "EN" to "English"
            )
            items(langTabs, key = { "trending_lang_${it.first}" }) { (code, label) ->
                FilterChip(
                    selected = selectedLang == code,
                    onClick = { selectedLang = code },
                    label = { Text(label, maxLines = 1) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("trending_lang_chip_${code.lowercase()}")
                )
            }
        }
        LazyRow(
            state = listState,
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(
                items = filteredItems.take(20),
                key = { "trending_card_${it.channel.id}" },
                contentType = { "vod_poster" }
            ) { item ->
                val ch = item.channel
                Box(modifier = Modifier.width(142.dp)) {
                    VodPosterCard(
                        item = item,
                        isRestricted = isChannelRestricted(ch),
                        onClick = { onCardClick(item) },
                        onFavoriteClick = { onFavoriteClick(ch) }
                    )
                    val badgeText = when {
                        ch.releaseYear >= 2024 -> "NEW"
                        ch.imdbRating >= 8.2f -> "TOP"
                        ch.isSeriesEpisode -> "SERIES"
                        else -> null
                    }
                    if (badgeText != null) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (badgeText == "NEW") {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.tertiary
                            },
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(start = 8.dp, top = 36.dp)
                        ) {
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                fontWeight = FontWeight.ExtraBold,
                                color = if (badgeText == "NEW") {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onTertiary
                                },
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HomeThrillerSeriesRail(
    seriesGroups: List<SeriesGroup>,
    onSelectSeries: (SeriesGroup) -> Unit,
    onSeeAllClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (seriesGroups.isEmpty()) return
    val listState = rememberLazyListState()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_thriller_series_section"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FeaturedCarouselHeader(
            title = "Thriller, Mystery & Acclaimed Series",
            subtitle = "Binge-worthy seasons & top-rated dramas",
            actionLabel = "All Series",
            onActionClick = onSeeAllClick,
            actionTag = "see_all_thriller_series"
        )
        LazyRow(
            state = listState,
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(
                items = seriesGroups.take(14),
                key = { "home_series_${it.seriesId}" },
                contentType = { "series_card" }
            ) { group ->
                val lead = group.episodes.firstOrNull()?.channel
                Card(
                    modifier = Modifier
                        .width(142.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelectSeries(group) }
                        .testTag("home_thriller_series_card_${group.seriesId}"),
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.onBackground.copy(alpha = 0.12f))
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(2f / 3f)
                                .background(
                                    Brush.linearGradient(listOf(DeepBackdropStart, DeepBackdropEnd))
                                )
                        ) {
                            if (lead != null) {
                                ChannelMediaArtwork(
                                    logoUrl = group.posterUrl.ifBlank { lead.logoUrl },
                                    streamUrl = lead.streamUrl,
                                    fallbackRes = genreBackdropRes(lead),
                                    contentDescription = group.title,
                                    aspectClass = MediaAspectClass.POSTER_2_3,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color(0x1807080F), Color(0xD807080F))
                                        )
                                    )
                            )
                            val rating = if (group.imdbRating > 0f) {
                                String.format(Locale.US, "%.1f", group.imdbRating)
                            } else if (group.ratingScore > 0f) {
                                String.format(Locale.US, "%.1f", group.ratingScore)
                            } else {
                                null
                            }
                            if (rating != null) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color.Black.copy(alpha = 0.72f),
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Star,
                                            contentDescription = null,
                                            tint = Color(0xFFFFC107),
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = rating,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.92f),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.VideoLibrary,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Text(
                                        text = "${group.episodes.size} EP",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }
                            Text(
                                text = group.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val meta = buildString {
                                if (group.language.isNotBlank()) append(group.language)
                                if (group.releaseYear > 0) {
                                    if (isNotEmpty()) append(" • ")
                                    append(group.releaseYear)
                                }
                            }.ifBlank { group.category }
                            Text(
                                text = meta,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = group.qualityLabel.ifBlank { "HD" },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HomeCuratedPicksRail(
    movies: List<CuratedMovieEntry>,
    onPlayLinkedChannel: (String) -> Unit,
    onSeeAllClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (movies.isEmpty()) return
    val context = LocalContext.current
    val listState = rememberLazyListState()
    var selectedLang by remember { mutableStateOf("ALL") }

    val filtered = remember(movies, selectedLang) {
        when (selectedLang) {
            "NP" -> movies.filter { it.languageBucket.contains("Nepali", true) }
            "HI" -> movies.filter {
                it.languageBucket.contains("Hindi", true) ||
                    it.languageBucket.contains("Malayalam", true) ||
                    (it.hindiDubAvailable && !it.languageBucket.contains("English", true))
            }
            "EN" -> movies.filter { it.languageBucket.contains("English", true) }
            else -> movies
        }.ifEmpty { movies }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_curated_picks_section"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FeaturedCarouselHeader(
            title = "Cinema Guide • Trailers & OTT",
            subtitle = "Top-rated Nepali, Hindi & English • Opens YouTube / Guide",
            actionLabel = "Directory",
            onActionClick = onSeeAllClick,
            actionTag = "see_all_curated_picks"
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val langTabs = listOf(
                "ALL" to "All (${movies.size})",
                "NP" to "Nepali",
                "HI" to "Hindi",
                "EN" to "English"
            )
            items(langTabs, key = { "curated_lang_${it.first}" }) { (code, label) ->
                FilterChip(
                    selected = selectedLang == code,
                    onClick = { selectedLang = code },
                    label = { Text(label, maxLines = 1) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.secondary,
                        selectedLabelColor = MaterialTheme.colorScheme.onSecondary
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("curated_lang_chip_${code.lowercase()}")
                )
            }
        }
        LazyRow(
            state = listState,
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(
                items = filtered.take(18),
                key = { "curated_pick_${it.id}" },
                contentType = { "curated_poster" }
            ) { movie ->
                CuratedTrendingPosterCard(
                    movie = movie,
                    onClick = {
                        val linkedId = movie.playableChannelId
                        if (!linkedId.isNullOrBlank()) {
                            onPlayLinkedChannel(linkedId)
                        } else {
                            runCatching {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(movie.trailerSearchUrl))
                                context.startActivity(intent)
                            }
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun CuratedTrendingPosterCard(
    movie: CuratedMovieEntry,
    onClick: () -> Unit
) {
    val accentGradient = remember(movie.languageBucket, movie.primaryGenre) {
        when {
            movie.languageBucket.contains("Nepali", true) -> listOf(Color(0xFF8E2433), Color(0xFF1A1E33))
            movie.languageBucket.contains("Hindi", true) -> listOf(Color(0xFF9C4D17), Color(0xFF18192C))
            movie.primaryGenre.contains("Thriller", true) || movie.primaryGenre.contains("Mystery", true) ->
                listOf(Color(0xFF1D3557), Color(0xFF0B0E1A))
            else -> listOf(Color(0xFF283593), Color(0xFF0E1224))
        }
    }

    Card(
        modifier = Modifier
            .width(146.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("curated_trending_card_${movie.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(2f / 3f)
                    .background(Brush.verticalGradient(accentGradient))
                    .padding(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopStart),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(7.dp),
                        color = Color.Black.copy(alpha = 0.68f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = null,
                                tint = Color(0xFFFFC107),
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = movie.formattedImdb,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(7.dp),
                        color = Color.White.copy(alpha = 0.18f)
                    ) {
                        Text(
                            text = movie.shortLanguageLabel.take(10),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                }
                Column(
                    modifier = Modifier.align(Alignment.BottomStart),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = movie.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${movie.year} • ${movie.primaryGenre}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.85f),
                        maxLines = 1
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val isPlayable = !movie.playableChannelId.isNullOrBlank()
                Text(
                    text = if (isPlayable) "Free In-App" else "Trailer Guide",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isPlayable) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(4.dp))
                Icon(
                    imageVector = if (isPlayable) Icons.Default.PlayArrow else Icons.AutoMirrored.Filled.OpenInNew,
                    contentDescription = if (isPlayable) "Play ${movie.title}" else "Open official trailer for ${movie.title}",
                    tint = if (isPlayable) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

@Composable
fun HomeDailyHabitQuickBar(
    nepaliLiveCount: Int,
    indiaLiveCount: Int,
    onLiveTvClick: () -> Unit,
    onNightStoriesClick: () -> Unit,
    onKidsCornerClick: () -> Unit,
    onSportsNewsClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .testTag("home_daily_habit_bar"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HabitShortcutTile(
                icon = Icons.Default.LiveTv,
                title = "Live TV",
                subtitle = if (nepaliLiveCount > 0 || indiaLiveCount > 0) "NP $nepaliLiveCount • IN $indiaLiveCount" else "NP • IN • Global",
                accent = MaterialTheme.colorScheme.primary,
                onClick = onLiveTvClick,
                tag = "habit_live_tv",
                compactVertical = true,
                modifier = Modifier.weight(1f)
            )
            HabitShortcutTile(
                icon = Icons.Default.AutoStories,
                title = "Night Stories",
                subtitle = "NP • HI • EN",
                accent = MaterialTheme.colorScheme.tertiary,
                onClick = onNightStoriesClick,
                tag = "habit_night_stories",
                compactVertical = true,
                modifier = Modifier.weight(1f)
            )
            HabitShortcutTile(
                icon = Icons.Default.ChildCare,
                title = "Kids Corner",
                subtitle = "PIN • Ad-Free",
                accent = MaterialTheme.colorScheme.secondary,
                onClick = onKidsCornerClick,
                tag = "habit_kids_corner",
                compactVertical = true,
                modifier = Modifier.weight(1f)
            )
        }
        if (onSportsNewsClick != null) {
            HabitShortcutTile(
                icon = Icons.Default.SportsCricket,
                title = "Live Sports Tracker & Calm Breaking News Desk",
                subtitle = "Cricket & Football scores (60s live) • Nepal, India & Global TV",
                accent = VerifiedEmerald,
                onClick = onSportsNewsClick,
                tag = "habit_sports_news",
                compactVertical = false,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun HabitShortcutTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit,
    tag: String,
    compactVertical: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(0.75.dp, accent.copy(alpha = 0.28f)),
        modifier = modifier
            .heightIn(min = 56.dp)
            .minimumInteractiveComponentSize()
            .testTag(tag)
    ) {
        if (compactVertical) {
            Column(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        } else {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accent,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
