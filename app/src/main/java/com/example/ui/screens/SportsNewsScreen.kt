package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SportsCricket
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.BreakingHeadlineItem
import com.example.data.model.LiveMatchEvent
import com.example.data.model.MatchStatusState
import com.example.data.model.NewsDigestUiState
import com.example.data.model.NewsRegionPillar
import com.example.data.model.SportKind
import com.example.data.model.SportsNewsUiState
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.VerifiedEmerald
import kotlinx.coroutines.delay

private enum class AndroidSportFilter(val label: String) {
    ALL("All"),
    LIVE("Live Now"),
    CRICKET("Cricket"),
    FOOTBALL("Football"),
    BASKETBALL("NBA"),
    AMERICAN_FOOTBALL("NFL"),
    HOCKEY("NHL"),
    OTHER("F1 & Tennis")
}

private enum class AndroidNewsFilter(val label: String, val region: NewsRegionPillar?) {
    ALL("All Regions", null),
    NEPAL("Nepal", NewsRegionPillar.NEPAL),
    INDIA("India", NewsRegionPillar.INDIA),
    WEST("West", NewsRegionPillar.WEST),
    GLOBAL("Global", NewsRegionPillar.GLOBAL)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SportsNewsScreen(
    sportsNewsState: SportsNewsUiState,
    newsDigestState: NewsDigestUiState,
    onRefresh: (Boolean) -> Unit,
    onWatchTargetChannel: (query: String, region: NewsRegionPillar, isNews: Boolean) -> Unit,
    onGenerateNewsDigest: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var sportFilter by rememberSaveable { mutableStateOf(AndroidSportFilter.ALL) }
    var newsFilter by rememberSaveable { mutableStateOf(AndroidNewsFilter.ALL) }

    // Active 60s refresh loop while Sports & News Desk is visible
    LaunchedEffect(Unit) {
        onRefresh(false)
        while (true) {
            delay(60_000L)
            onRefresh(false)
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("sports_news_screen"),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Sports & Breaking News",
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (sportsNewsState is SportsNewsUiState.Ready) {
                            Text(
                                text = "Synced ${sportsNewsState.updatedAtLabel} • Calm Ad-Light Desk",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("sports_news_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { onRefresh(true) },
                        modifier = Modifier.testTag("sports_news_refresh_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Refresh live scores and news"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        val filteredMatches = remember(sportsNewsState, sportFilter) {
            val ready = sportsNewsState as? SportsNewsUiState.Ready ?: return@remember emptyList()
            ready.matches.filter { m ->
                when (sportFilter) {
                    AndroidSportFilter.ALL -> true
                    AndroidSportFilter.LIVE -> m.statusState == MatchStatusState.LIVE
                    AndroidSportFilter.CRICKET -> m.sport == SportKind.CRICKET
                    AndroidSportFilter.FOOTBALL -> m.sport == SportKind.FOOTBALL
                    AndroidSportFilter.BASKETBALL -> m.sport == SportKind.BASKETBALL
                    AndroidSportFilter.AMERICAN_FOOTBALL -> m.sport == SportKind.AMERICAN_FOOTBALL
                    AndroidSportFilter.HOCKEY -> m.sport == SportKind.HOCKEY
                    AndroidSportFilter.OTHER -> m.sport == SportKind.MOTORSPORT || m.sport == SportKind.TENNIS || m.sport == SportKind.BASEBALL
                }
            }
        }
        val filteredHeadlines = remember(sportsNewsState, newsFilter) {
            val ready = sportsNewsState as? SportsNewsUiState.Ready ?: return@remember emptyList()
            val target = newsFilter.region
            if (target == null) ready.headlines
            else ready.headlines.filter { it.regionPillar == target }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 840.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 24/7 Live News & Sports Stream Switcher + 60s Digest
                item(key = "desk_controls") {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                        tonalElevation = 2.dp,
                        shadowElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth()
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
                                Text(
                                    text = "24/7 Live Broadcast Desks",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                OutlinedButton(
                                    onClick = onGenerateNewsDigest,
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    enabled = newsDigestState !is NewsDigestUiState.Loading && sportsNewsState is SportsNewsUiState.Ready,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("news_60s_digest_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("60s Calm Digest", style = MaterialTheme.typography.labelMedium)
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val quickDesks = listOf(
                                    Triple("Nepal Desk", "kantipur ap1 news24 nepal", NewsRegionPillar.NEPAL to true),
                                    Triple("India Desk", "ndtv dd news aaj tak india", NewsRegionPillar.INDIA to true),
                                    Triple("Global World TV", "al jazeera dw bbc world", NewsRegionPillar.GLOBAL to true),
                                    Triple("Sports Live", "sports cricket football dd sports", NewsRegionPillar.GLOBAL to false)
                                )
                                quickDesks.forEach { (label, query, regionPair) ->
                                    OutlinedButton(
                                        onClick = { onWatchTargetChannel(query, regionPair.first, regionPair.second) },
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.LiveTv,
                                            contentDescription = label,
                                            modifier = Modifier.size(15.dp),
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                    }
                                }
                            }

                            when (newsDigestState) {
                                NewsDigestUiState.Idle -> Unit
                                NewsDigestUiState.Loading -> {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                        Text(
                                            text = "Summarizing regional headlines calmly…",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                is NewsDigestUiState.Error -> {
                                    Text(
                                        text = newsDigestState.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                                is NewsDigestUiState.Ready -> {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                                    Text(
                                        text = newsDigestState.digest.summary,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    newsDigestState.digest.bullets.forEach { b ->
                                        Text(
                                            text = "• $b",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                when (sportsNewsState) {
                    SportsNewsUiState.Idle, SportsNewsUiState.Loading -> {
                        item(key = "loading_state") {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                                    Text("Fetching live Cricket, Football & Breaking News feeds…")
                                }
                            }
                        }
                    }
                    is SportsNewsUiState.Error -> {
                        item(key = "error_state") {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = sportsNewsState.message,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                    Button(
                                        onClick = { onRefresh(true) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Text("Retry Feed")
                                    }
                                }
                            }
                        }
                    }
                    is SportsNewsUiState.Ready -> {

                        // Live Sports Filter Row
                        item(key = "sports_header") {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Live Multi-Sport Scoreboards (ESPN & Cricinfo)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    AndroidSportFilter.entries.forEach { f ->
                                        FilterChip(
                                            selected = sportFilter == f,
                                            onClick = { sportFilter = f },
                                            label = { Text(f.label) },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        )
                                    }
                                }
                            }
                        }

                        if (filteredMatches.isEmpty()) {
                            item(key = "empty_matches") {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "No fixtures match this filter right now. Switch to All Matches to view upcoming schedules.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                            }
                        } else {
                            items(filteredMatches.take(16), key = { it.id }) { match ->
                                LiveMatchScoreCard(
                                    match = match,
                                    onWatchLive = {
                                        onWatchTargetChannel(
                                            match.recommendedChannelQuery,
                                            match.regionPillar,
                                            false
                                        )
                                    }
                                )
                            }
                        }

                        // Calm Breaking News Header + Region Filter
                        item(key = "news_header") {
                            Column(
                                modifier = Modifier.padding(top = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Calm Breaking News Desk",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    AndroidNewsFilter.entries.forEach { f ->
                                        FilterChip(
                                            selected = newsFilter == f,
                                            onClick = { newsFilter = f },
                                            label = { Text(f.label) },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        )
                                    }
                                }
                            }
                        }

                        items(filteredHeadlines.take(24), key = { it.id }) { headline ->
                            BreakingHeadlineCard(
                                headline = headline,
                                onWatchRegionTv = {
                                    onWatchTargetChannel(
                                        headline.recommendedChannelQuery,
                                        headline.regionPillar,
                                        true
                                    )
                                },
                                onOpenLink = {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Intent.ACTION_VIEW, Uri.parse(headline.url))
                                        )
                                    }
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
private fun LiveMatchScoreCard(
    match: LiveMatchEvent,
    onWatchLive: () -> Unit
) {
    val isLive = match.statusState == MatchStatusState.LIVE
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = 1.dp,
            color = if (isLive) LiveCrimson.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
        ),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("match_card_${match.id}")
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
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (match.sport == SportKind.CRICKET) Icons.Default.SportsCricket else Icons.Default.SportsSoccer,
                        contentDescription = match.sport.label,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "${match.sport.label} • ${match.league} • ${match.sourceName}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isLive) LiveCrimson else MaterialTheme.colorScheme.surfaceContainerHighest
                ) {
                    Text(
                        text = match.statusState.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isLive) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = match.homeTeam,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = if (match.statusState == MatchStatusState.UPCOMING) "vs" else match.homeScore,
                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                    fontWeight = if (match.statusState == MatchStatusState.UPCOMING) FontWeight.Medium else FontWeight.ExtraBold,
                    color = if (match.statusState == MatchStatusState.UPCOMING) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = match.awayTeam,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = if (match.statusState == MatchStatusState.UPCOMING) match.statusDetail else match.awayScore,
                    style = if (match.statusState == MatchStatusState.UPCOMING) MaterialTheme.typography.labelMedium else MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                    fontWeight = if (match.statusState == MatchStatusState.UPCOMING) FontWeight.SemiBold else FontWeight.ExtraBold,
                    color = if (match.statusState == MatchStatusState.UPCOMING) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = match.statusDetail,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = onWatchLive,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Default.Tv, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Watch Live", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun BreakingHeadlineCard(
    headline: BreakingHeadlineItem,
    onWatchRegionTv: () -> Unit,
    onOpenLink: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        shadowElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("headline_card_${headline.id}")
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
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Newspaper,
                        contentDescription = null,
                        tint = VerifiedEmerald,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "${headline.regionPillar.label} • ${headline.sourceName}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Text(
                text = headline.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            if (headline.summary.isNotBlank() && headline.summary != headline.title) {
                Text(
                    text = headline.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onWatchRegionTv,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Default.Tv, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Watch ${headline.regionPillar.label} TV", style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = onOpenLink,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Read", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}
