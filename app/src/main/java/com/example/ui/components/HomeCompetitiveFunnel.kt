package com.example.ui.components

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import com.example.data.model.ChannelEntity
import com.example.data.model.ChannelWithPrograms
import com.example.data.model.DailyHabitStats
import com.example.data.model.DiscoveryHelpers
import com.example.data.model.MediaReviewEntryDoc
import com.example.data.model.ReleaseRadarItem
import com.example.data.model.StudyGroupRoomDoc
import com.example.ui.theme.SauraCobaltBlue
import com.example.ui.theme.SauraSkyCyan
import com.example.ui.theme.VerifiedEmerald
import com.example.ui.theme.WarningAmber

@Composable
fun HomeDailyStreakConciergeCard(
    habitStats: DailyHabitStats,
    resumeTitle: String?,
    onInstantPlayClick: () -> Unit,
    onOpenStudyGroups: () -> Unit,
    onOpenReviewsHub: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .testTag("home_daily_streak_concierge"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 4.dp,
        shadowElevation = 4.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.38f))
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                            Color.Transparent
                        )
                    )
                )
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
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = WarningAmber.copy(alpha = 0.16f),
                        border = BorderStroke(0.75.dp, WarningAmber.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocalFireDepartment,
                                contentDescription = "Daily Streak",
                                tint = WarningAmber,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "${habitStats.currentStreakDays}d Streak",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = WarningAmber
                            )
                        }
                    }
                    Text(
                        text = "${habitStats.dailyActiveMinutes}/${habitStats.dailyGoalMinutes}m goal",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }

                Button(
                    onClick = onInstantPlayClick,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("home_instant_play_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Bolt,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (!resumeTitle.isNullOrBlank()) "Resume Now" else "Instant Play",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }

            LinearProgressIndicator(
                progress = { habitStats.goalProgressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(50)),
                color = SauraSkyCyan,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenStudyGroups,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("concierge_study_groups_btn")
                ) {
                    Icon(Icons.Default.Groups, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Study Lounge", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = onOpenReviewsHub,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("concierge_reviews_hub_btn")
                ) {
                    Icon(Icons.Default.RateReview, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Movie Reviews", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
fun HomeRecentPositiveMoviesRail(
    items: List<ChannelWithPrograms>,
    isChannelRestricted: (ChannelEntity) -> Boolean,
    onCardClick: (ChannelWithPrograms) -> Unit,
    onFavoriteClick: (ChannelEntity) -> Unit,
    onOpenReviewsHub: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) return
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_recent_positive_section"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FeaturedCarouselHeader(
            title = "Recent Movies • Wide Positive Reviews",
            subtitle = "Verified 80%+ audience & critic consensus ready to watch free",
            actionLabel = "Reviews Hub",
            onActionClick = onOpenReviewsHub,
            actionTag = "see_all_recent_positive_reviews"
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(
                items = items.take(18),
                key = { "pos_movie_${it.channel.id}" },
                contentType = { "vod_poster" }
            ) { item ->
                val ch = item.channel
                Box(modifier = Modifier.width(146.dp)) {
                    VodPosterCard(
                        item = item,
                        isRestricted = isChannelRestricted(ch),
                        onClick = { onCardClick(item) },
                        onFavoriteClick = { onFavoriteClick(ch) }
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = VerifiedEmerald.copy(alpha = 0.92f),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(start = 8.dp, top = 36.dp)
                    ) {
                        Text(
                            text = "${ch.resolvedPositivePct}% +",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF042617),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun HomeReleaseRadarCarousel(
    items: List<ReleaseRadarItem>,
    onPlayLinkedChannel: (String) -> Unit,
    onOpenReviewsHub: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) return
    val context = LocalContext.current
    var kindFilter by rememberSaveable { mutableStateOf("ALL") }
    val filtered = remember(items, kindFilter) {
        when (kindFilter) {
            "MOVIE" -> items.filter { it.mediaKind.equals("MOVIE", true) }
            "SERIES" -> items.filter { it.mediaKind.equals("SERIES", true) }
            else -> items
        }.ifEmpty { items }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_release_radar_section"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FeaturedCarouselHeader(
            title = "Latest Movies & Series Release Radar",
            subtitle = "Legal trailers, TVMaze premieres & where to stream",
            actionLabel = "All Reviews",
            onActionClick = onOpenReviewsHub,
            actionTag = "see_all_radar_reviews"
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val pills = listOf("ALL" to "All (${items.size})", "MOVIE" to "Movies", "SERIES" to "Series")
            items(pills, key = { "radar_kind_${it.first}" }) { (code, label) ->
                FilterChip(
                    selected = kindFilter == code,
                    onClick = { kindFilter = code },
                    label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("radar_filter_${code.lowercase()}")
                )
            }
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(filtered.take(16), key = { "radar_card_${it.id}" }) { radar ->
                Card(
                    modifier = Modifier
                        .width(172.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            if (radar.isPlayableInApp && !radar.playableStreamId.isNullOrBlank()) {
                                onPlayLinkedChannel(radar.playableStreamId)
                            } else {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(radar.trailerSearchUrl)))
                                }
                            }
                        }
                        .testTag("radar_card_${radar.id}"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(2f / 3f)
                                .background(Color(0xFF0A1022))
                        ) {
                            ChannelMediaArtwork(
                                logoUrl = radar.posterUrl,
                                fallbackRes = genreBackdropRes("Movies", radar.genresCsv, radar.language),
                                contentDescription = radar.title,
                                aspectClass = MediaAspectClass.POSTER_2_3,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                Color.Black.copy(alpha = 0.25f),
                                                Color.Transparent,
                                                Color.Black.copy(alpha = 0.88f)
                                            )
                                        )
                                    )
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .align(Alignment.TopStart)
                                    .padding(8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(7.dp),
                                    color = VerifiedEmerald.copy(alpha = 0.92f)
                                ) {
                                    Text(
                                        text = "${radar.positiveConsensusPct}%",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFF042617),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(7.dp),
                                    color = Color.Black.copy(alpha = 0.72f)
                                ) {
                                    Text(
                                        text = radar.mediaKind,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(9.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = radar.platformTag,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = SauraSkyCyan,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = radar.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(radar.trailerSearchUrl)))
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(3.dp))
                                Text("Trailer", style = MaterialTheme.typography.labelSmall)
                            }
                            TextButton(
                                onClick = {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(radar.watchProviderUrl)))
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(13.dp))
                                Spacer(Modifier.width(3.dp))
                                Text("Watch", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HomeStudyAndCoursesRail(
    studyGroups: List<StudyGroupRoomDoc>,
    openCourses: List<ChannelWithPrograms>,
    onSelectStudyGroup: (String) -> Unit,
    onPlayCourse: (ChannelEntity) -> Unit,
    onOpenStudyLounge: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (studyGroups.isEmpty() && openCourses.isEmpty()) return
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_study_groups_section"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FeaturedCarouselHeader(
            title = "Study Groups & Open Courses",
            subtitle = "MIT OCW, IIT NPTEL & NASA+ with synced Pomodoro focus rooms",
            actionLabel = "Study Lounge",
            onActionClick = onOpenStudyLounge,
            actionTag = "see_all_study_groups"
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(studyGroups.take(6), key = { "home_room_${it.id}" }) { room ->
                Card(
                    modifier = Modifier
                        .width(248.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            onSelectStudyGroup(room.id)
                            onOpenStudyLounge()
                        }
                        .testTag("home_study_room_${room.id}"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                    border = BorderStroke(0.75.dp, SauraSkyCyan.copy(alpha = 0.4f))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = SauraCobaltBlue.copy(alpha = 0.22f)
                            ) {
                                Text(
                                    text = "${room.subjectArea} • ${room.focusDurationMin}m",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SauraSkyCyan,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Text(
                                text = "${room.memberCount} active",
                                style = MaterialTheme.typography.labelSmall,
                                color = VerifiedEmerald,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = room.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = room.description ?: room.activeStreamTitle ?: "Co-study Pomodoro sprint",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            items(openCourses.take(8), key = { "home_course_${it.channel.id}" }) { item ->
                val ch = item.channel
                Card(
                    modifier = Modifier
                        .width(228.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onPlayCourse(ch) }
                        .testTag("home_course_card_${ch.id}"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                        ) {
                            ChannelMediaArtwork(
                                logoUrl = ch.logoUrl,
                                streamUrl = ch.streamUrl,
                                fallbackRes = genreBackdropRes(ch),
                                contentDescription = ch.name,
                                aspectClass = MediaAspectClass.WIDESCREEN_16_9,
                                modifier = Modifier.fillMaxSize()
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color.Black.copy(alpha = 0.72f),
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Default.School, contentDescription = null, tint = SauraSkyCyan, modifier = Modifier.size(12.dp))
                                    Text(
                                        text = ch.sourceOrigin.take(14),
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = ch.name,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${ch.durationLabel.ifBlank { "Lecture" }} • Free Open Edu",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HomeReviewsPreviewRail(
    reviews: List<MediaReviewEntryDoc>,
    onOpenReviewsHub: () -> Unit,
    onVoteHelpful: (streamId: String, ownerUid: String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (reviews.isEmpty()) return
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_reviews_preview_section"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FeaturedCarouselHeader(
            title = "Trending Community Reviews",
            subtitle = "Real viewer verdicts, spoiler-safe critiques & Watch Diary picks",
            actionLabel = "Write Review",
            onActionClick = onOpenReviewsHub,
            actionTag = "see_all_community_reviews"
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(reviews.take(10), key = { "home_rev_${it.streamId}_${it.userId}" }) { rev ->
                Card(
                    modifier = Modifier
                        .width(268.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onOpenReviewsHub),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = rev.streamTitle,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                Icon(Icons.Default.Star, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(14.dp))
                                Text(
                                    text = "${rev.starRating}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Text(
                            text = rev.headline,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (rev.containsSpoilers) "Tap to reveal spoiler review in Reviews Hub" else rev.reviewText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${rev.authorName} • ${rev.verdict.label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = SauraSkyCyan,
                                maxLines = 1
                            )
                            TextButton(
                                onClick = { onVoteHelpful(rev.streamId, rev.userId) },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Default.ThumbUp, contentDescription = "Mark helpful", modifier = Modifier.size(13.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("${rev.helpfulCount}", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HomeSpiritualAndYogaRail(
    items: List<ChannelWithPrograms>,
    onCardClick: (ChannelEntity) -> Unit,
    onSeeAllClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) return
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_spiritual_yoga_section"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FeaturedCarouselHeader(
            title = "Spiritual Darshan & Mindful Yoga",
            subtitle = "Pashupatinath live, sacred Aarti, Buddhist chants & daily yoga",
            actionLabel = "All Sacred",
            onActionClick = onSeeAllClick,
            actionTag = "see_all_spiritual_yoga"
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(items.take(10), key = { "home_sp_${it.channel.id}" }) { entry ->
                val ch = entry.channel
                Card(
                    modifier = Modifier
                        .width(220.dp)
                        .clickable { onCardClick(ch) }
                        .testTag("home_sp_card_${ch.id}"),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                    border = BorderStroke(1.dp, Color(0x2EFFFFFF))
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(124.dp)
                        ) {
                            ChannelMediaArtwork(
                                logoUrl = ch.logoUrl,
                                streamUrl = ch.streamUrl,
                                fallbackRes = genreBackdropRes(ch),
                                contentDescription = ch.name,
                                aspectClass = MediaAspectClass.WIDESCREEN_16_9,
                                modifier = Modifier.fillMaxSize()
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color(0xCC09121D),
                                border = BorderStroke(0.5.dp, Color(0x4038BDF8)),
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(8.dp)
                            ) {
                                Text(
                                    text = if (DiscoveryHelpers.isSpiritualDevotional(ch)) "🕉️ Devotional" else "🧘 Wellness",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF7DD3FC),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            if (ch.durationLabel.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = Color(0xCC000000),
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(6.dp)
                                ) {
                                    Text(
                                        text = ch.durationLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = ch.name,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = ch.sourceOrigin,
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "★ ${String.format(Locale.US, "%.1f", ch.ratingScore)}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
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
}

