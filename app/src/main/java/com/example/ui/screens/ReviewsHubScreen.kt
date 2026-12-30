package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ChannelEntity
import com.example.data.model.ReviewVerdictTag
import com.example.ui.components.ChannelMediaArtwork
import com.example.ui.components.MediaAspectClass
import com.example.ui.components.genreBackdropRes
import com.example.ui.theme.SauraCobaltBlue
import com.example.ui.theme.SauraSkyCyan
import com.example.ui.theme.VerifiedEmerald
import com.example.ui.theme.WarningAmber
import com.example.ui.viewmodel.OttMainUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReviewsHubScreen(
    state: OttMainUiState,
    onWatchChannel: (ChannelEntity) -> Unit,
    onSubmitReview: (
        streamId: String,
        streamTitle: String,
        posterUrl: String?,
        starRating: Double,
        headline: String,
        reviewText: String,
        containsSpoilers: Boolean,
        verdictTag: ReviewVerdictTag
    ) -> Unit,
    onVoteHelpful: (streamId: String, ownerUid: String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var selectedVerdictFilter by rememberSaveable { mutableStateOf("ALL") }
    var revealedSpoilerIds by remember { mutableStateOf(setOf<String>()) }
    var showComposerSheet by rememberSaveable { mutableStateOf(false) }

    val filteredReviews = remember(state.communityReviews, selectedVerdictFilter) {
        when (selectedVerdictFilter) {
            "ALL" -> state.communityReviews
            else -> state.communityReviews.filter { it.verdictTag.equals(selectedVerdictFilter, true) }
        }
    }

    val reviewTargetChoices = remember(state.recentPositiveMovies, state.playableMovies, state.releaseRadarItems) {
        val streamCandidates = (state.recentPositiveMovies + state.playableMovies)
            .distinctBy { it.channel.id }
            .take(18)
            .map { Triple(it.channel.id, it.channel.name, it.channel.logoUrl.ifBlank { null }) }
        val radarCandidates = state.releaseRadarItems
            .take(10)
            .map { Triple(it.id, it.title, it.posterUrl.ifBlank { null }) }
        (streamCandidates + radarCandidates).distinctBy { it.first }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showComposerSheet = true },
                containerColor = SauraCobaltBlue,
                contentColor = Color.White,
                modifier = Modifier.testTag("reviews_compose_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Write Review")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("reviews_hub_screen"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("reviews_back_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                        Column {
                            Text(
                                text = "SauraTV Reviews & Consensus",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "Verified community ratings, Watch Diary & positive picks",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = { showComposerSheet = true },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("reviews_write_header_btn")
                    ) {
                        Icon(Icons.Default.RateReview, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Review")
                    }
                }
            }

            if (state.recentPositiveMovies.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Consensus Leaderboard (80%+ Positive)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(state.recentPositiveMovies.take(12), key = { "leader_${it.channel.id}" }) { item ->
                                val ch = item.channel
                                val agg = state.reviewAggregates[ch.id]
                                val pct = agg?.positivePct ?: ch.resolvedPositivePct
                                Card(
                                    modifier = Modifier
                                        .width(156.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable { onWatchChannel(ch) }
                                        .testTag("reviews_leader_${ch.id}"),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                    border = BorderStroke(0.75.dp, VerifiedEmerald.copy(alpha = 0.45f))
                                ) {
                                    Column {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .aspectRatio(2f / 3f)
                                        ) {
                                            ChannelMediaArtwork(
                                                logoUrl = ch.logoUrl,
                                                streamUrl = ch.streamUrl,
                                                fallbackRes = genreBackdropRes(ch),
                                                contentDescription = ch.name,
                                                aspectClass = MediaAspectClass.POSTER_2_3,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = VerifiedEmerald.copy(alpha = 0.92f),
                                                modifier = Modifier
                                                    .align(Alignment.TopStart)
                                                    .padding(8.dp)
                                            ) {
                                                Text(
                                                    text = "$pct% +",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = Color(0xFF042617),
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(
                                                text = ch.name,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            LinearProgressIndicator(
                                                progress = { (pct / 100f).coerceIn(0f, 1f) },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(4.dp)
                                                    .clip(RoundedCornerShape(50)),
                                                color = VerifiedEmerald
                                            )
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = SauraSkyCyan, modifier = Modifier.size(14.dp))
                                                Text("Play Free", style = MaterialTheme.typography.labelSmall, color = SauraSkyCyan)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val filters = listOf("ALL" to "All Reviews") +
                        ReviewVerdictTag.entries.map { it.name to it.label }
                    items(filters, key = { "verdict_${it.first}" }) { (code, label) ->
                        FilterChip(
                            selected = selectedVerdictFilter == code,
                            onClick = { selectedVerdictFilter = code },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SauraCobaltBlue,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("reviews_filter_${code.lowercase()}")
                        )
                    }
                }
            }

            if (state.userRatings.isNotEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(0.75.dp, SauraSkyCyan.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "My Watch Diary (${state.userRatings.size} rated titles)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Your personal half-star verdicts sync across Android & Web automatically.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            items(
                items = filteredReviews,
                key = { "rev_${it.streamId}_${it.userId}_${it.id}" }
            ) { rev ->
                val spoilerKey = "${rev.streamId}_${rev.userId}"
                val isSpoilerRevealed = spoilerKey in revealedSpoilerIds
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("review_card_${rev.streamId}"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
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
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = rev.streamTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${rev.authorName} • ${rev.watchedDateIso.ifBlank { "Verified" }}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (rev.verdict.isPositive) VerifiedEmerald.copy(alpha = 0.16f) else WarningAmber.copy(alpha = 0.18f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Default.Star, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(13.dp))
                                    Text(
                                        text = "${rev.starRating} • ${rev.verdict.label}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (rev.verdict.isPositive) VerifiedEmerald else WarningAmber
                                    )
                                }
                            }
                        }

                        if (rev.headline.isNotBlank()) {
                            Text(
                                text = rev.headline,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        if (rev.containsSpoilers && !isSpoilerRevealed) {
                            OutlinedButton(
                                onClick = { revealedSpoilerIds = revealedSpoilerIds + spoilerKey },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("reveal_spoiler_${rev.streamId}"),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Contains Spoilers • Tap to Reveal")
                            }
                        } else {
                            Text(
                                text = rev.reviewText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val matchingChannel = state.allChannels.firstOrNull { it.channel.id == rev.streamId }?.channel
                            if (matchingChannel != null) {
                                TextButton(
                                    onClick = { onWatchChannel(matchingChannel) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Watch Title")
                                }
                            } else {
                                Spacer(Modifier.width(1.dp))
                            }
                            TextButton(
                                onClick = { onVoteHelpful(rev.streamId, rev.userId) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("helpful_vote_${rev.streamId}")
                            ) {
                                Icon(Icons.Default.ThumbUp, contentDescription = "Mark helpful", modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Helpful (${rev.helpfulCount})")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showComposerSheet) {
        var chosenTarget by remember { mutableStateOf(reviewTargetChoices.firstOrNull()) }
        var starRating by remember { mutableDoubleStateOf(4.5) }
        var headline by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        var verdict by remember { mutableStateOf(ReviewVerdictTag.MUST_WATCH) }
        var containsSpoilers by remember { mutableStateOf(false) }

        ModalBottomSheet(
            onDismissRequest = { showComposerSheet = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Write a Community Review",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                if (reviewTargetChoices.isNotEmpty()) {
                    Text("Select Title", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(reviewTargetChoices, key = { "pick_${it.first}" }) { target ->
                            FilterChip(
                                selected = chosenTarget?.first == target.first,
                                onClick = { chosenTarget = target },
                                label = { Text(target.second, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                    }
                }

                Text("Rating: $starRating ★", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val steps = listOf(1.0, 2.0, 2.5, 3.0, 3.5, 4.0, 4.5, 5.0)
                    items(steps) { step ->
                        FilterChip(
                            selected = starRating == step,
                            onClick = { starRating = step },
                            label = { Text("$step★") },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                }

                Text("Verdict Tag", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ReviewVerdictTag.entries.forEach { tag ->
                        FilterChip(
                            selected = verdict == tag,
                            onClick = { verdict = tag },
                            label = { Text(tag.label) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                }

                OutlinedTextField(
                    value = headline,
                    onValueChange = { headline = it },
                    label = { Text("Headline") },
                    placeholder = { Text("Smart pacing, unforgettable finale...") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("review_headline_input")
                )

                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text("Your Review") },
                    placeholder = { Text("Share what worked for you (keeps spoiler-safe)...") },
                    minLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("review_body_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Contains Spoilers", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = containsSpoilers, onCheckedChange = { containsSpoilers = it })
                }

                Button(
                    onClick = {
                        val target = chosenTarget ?: Triple("vault_general", "SauraTV Feature", null)
                        onSubmitReview(
                            target.first,
                            target.second,
                            target.third,
                            starRating,
                            headline,
                            body,
                            containsSpoilers,
                            verdict
                        )
                        showComposerSheet = false
                    },
                    enabled = body.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = SauraCobaltBlue, contentColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("review_publish_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Publish Review", fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}
