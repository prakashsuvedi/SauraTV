package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SmartDisplay
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import com.example.data.model.ChannelEntity
import com.example.data.model.ContentSourceType
import com.example.data.model.MaturityRating
import com.example.data.model.StoryAudience
import com.example.data.model.StoryLanguage
import com.example.data.model.VerificationStatus
import com.example.ui.theme.PureWhite
import com.example.ui.theme.WarningAmber

data class CuratedYouTubeStoryChannel(
    val id: String,
    val name: String,
    val language: StoryLanguage,
    val audience: StoryAudience,
    val tag: String,
    val description: String,
    val channelUrl: String,
    val sampleLabel: String
)

object YouTubeStoryDirectory {
    val curatedChannels: List<CuratedYouTubeStoryChannel> = listOf(
        CuratedYouTubeStoryChannel(
            id = "yt_story_saigrace",
            name = "Saigrace Pokharel",
            language = StoryLanguage.NEPALI,
            audience = StoryAudience.DAILY_NIGHT,
            tag = "Adult Night Audio Novel",
            description = "Emotional Nepali audio storytelling and late-night narration.",
            channelUrl = "https://www.youtube.com/channel/UCqPbJJw1gQZqGFFb9hwBmBA",
            sampleLabel = "Open Nepali Night Stories"
        ),
        CuratedYouTubeStoryChannel(
            id = "yt_story_yala_kids",
            name = "Yala Kids Channel",
            language = StoryLanguage.NEPALI,
            audience = StoryAudience.KIDS,
            tag = "Bal Katha & Folklore",
            description = "Soothing Nepali children's stories, folktales, and Room to Read tales.",
            channelUrl = "https://www.youtube.com/@YalaKidsChannel",
            sampleLabel = "Open Nepali Kids Stories"
        ),
        CuratedYouTubeStoryChannel(
            id = "yt_story_binisha",
            name = "Voice of Binisha",
            language = StoryLanguage.NEPALI,
            audience = StoryAudience.GENERAL,
            tag = "Nepali Katha",
            description = "Deeply narrated Nepali novels and heartwarming real-life stories.",
            channelUrl = "https://www.youtube.com/results?search_query=Voice+of+Binisha+Nepali+Katha",
            sampleLabel = "Explore Nepali Katha"
        ),
        CuratedYouTubeStoryChannel(
            id = "yt_story_kookoo_hi",
            name = "Koo Koo TV Hindi",
            language = StoryLanguage.HINDI,
            audience = StoryAudience.KIDS,
            tag = "Animated Moral Tales",
            description = "Popular Hindi fairy tales and classic bedtime moral stories for children.",
            channelUrl = "https://www.youtube.com/channel/UCZNr3-bxFbzfLzbiJ_rJ5zw",
            sampleLabel = "Open Hindi Kids Tales"
        ),
        CuratedYouTubeStoryChannel(
            id = "yt_story_neelesh_hi",
            name = "Neelesh Misra",
            language = StoryLanguage.HINDI,
            audience = StoryAudience.DAILY_NIGHT,
            tag = "Yaadon Ka Idiot Box",
            description = "Acclaimed Hindi night audio stories of nostalgia, romance, and calm reflection.",
            channelUrl = "https://www.youtube.com/@NeeleshMisra",
            sampleLabel = "Open Hindi Night Stories"
        ),
        CuratedYouTubeStoryChannel(
            id = "yt_story_english_fairy",
            name = "English Fairy Tales",
            language = StoryLanguage.ENGLISH,
            audience = StoryAudience.KIDS,
            tag = "Kids Bedtime Classics",
            description = "Gentle animated fairy tales and timeless bedtime stories for children.",
            channelUrl = "https://www.youtube.com/channel/UC8mWYDxedkJmUReAiA3ze9w",
            sampleLabel = "Open English Fairy Tales"
        ),
        CuratedYouTubeStoryChannel(
            id = "yt_story_get_sleepy",
            name = "Get Sleepy",
            language = StoryLanguage.ENGLISH,
            audience = StoryAudience.DAILY_NIGHT,
            tag = "Adult Sleep Stories",
            description = "Soothing sleep stories and calm audioscapes crafted for deep rest.",
            channelUrl = "https://www.youtube.com/channel/UCtOOJcon2npC5P3aebUzKpQ",
            sampleLabel = "Open Sleep Stories"
        ),
        CuratedYouTubeStoryChannel(
            id = "yt_story_nothing_much",
            name = "Nothing Much Happens",
            language = StoryLanguage.ENGLISH,
            audience = StoryAudience.DAILY_NIGHT,
            tag = "Cozy Bedtime Audio",
            description = "Quiet, gentle stories read slowly twice to calm busy minds before sleep.",
            channelUrl = "https://www.youtube.com/@NothingMuchHappens",
            sampleLabel = "Open Cozy Stories"
        )
    )

    fun toPlayableEntity(ch: CuratedYouTubeStoryChannel): ChannelEntity = ChannelEntity(
        id = ch.id,
        name = ch.name,
        countryCode = when (ch.language) {
            StoryLanguage.NEPALI -> "np"
            StoryLanguage.HINDI -> "in"
            else -> "us"
        },
        countryName = when (ch.language) {
            StoryLanguage.NEPALI -> "Nepal"
            StoryLanguage.HINDI -> "India"
            else -> "Global"
        },
        flagEmoji = ch.language.flagEmoji,
        category = "Story",
        streamUrl = ch.channelUrl,
        lyngsatPageUrl = ch.channelUrl,
        logoUrl = "",
        language = ch.language.shortLabel,
        audioLanguages = ch.language.shortLabel,
        maturityRating = if (ch.audience == StoryAudience.KIDS) MaturityRating.G.code else MaturityRating.PG.code,
        verificationStatus = VerificationStatus.VERIFIED.name,
        sourceOrigin = "YouTube Stories (Ad-Free)",
        sourceType = ContentSourceType.YOUTUBE.name,
        durationLabel = ch.audience.shortLabel.uppercase(),
        creatorHandle = ch.name,
        description = ch.description,
        isPublished = true,
        qualityLabel = "HD",
        ratingScore = 4.8f,
        reviewCount = 950,
        genresCsv = "Story,${ch.language.shortLabel},${ch.audience.shortLabel}"
    )
}

@Composable
fun YouTubeStoriesStrip(
    selectedLanguage: StoryLanguage,
    selectedAudience: StoryAudience,
    liveStoryItems: List<ChannelEntity>,
    onPlayYouTubeStory: (ChannelEntity) -> Unit,
    onStartNightWindDown: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val filteredChannels = YouTubeStoryDirectory.curatedChannels.filter { ch ->
        (selectedLanguage == StoryLanguage.ALL || ch.language == selectedLanguage) &&
            (selectedAudience == StoryAudience.ALL || ch.audience == selectedAudience)
    }
    val filteredEpisodes = liveStoryItems.filter { ch ->
        val langOk = selectedLanguage == StoryLanguage.ALL ||
            ch.language.contains(selectedLanguage.shortLabel, ignoreCase = true)
        val audOk = selectedAudience == StoryAudience.ALL ||
            ch.durationLabel.contains(selectedAudience.shortLabel, ignoreCase = true) ||
            ch.genresCsv.contains(selectedAudience.shortLabel, ignoreCase = true)
        langOk && audOk
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Signature Daily Night Wind-Down Strip
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("stories_night_wind_down_bar"),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.35f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Bedtime,
                        contentDescription = "Daily Night Wind-Down",
                        tint = WarningAmber,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Daily Night Wind-Down",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Set sleep timer • Zero ads on Stories & Kids",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(
                        onClick = { onStartNightWindDown(15) },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = WarningAmber.copy(alpha = 0.2f), contentColor = WarningAmber),
                        modifier = Modifier.testTag("night_timer_15m_button")
                    ) {
                        Text("15m", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = { onStartNightWindDown(30) },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = PureWhite),
                        modifier = Modifier.testTag("night_timer_30m_button")
                    ) {
                        Text("30m", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Section Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.SmartDisplay,
                    contentDescription = "YouTube Stories",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "YouTube Video & Night Audio Stories",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = "Ad-Free",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = WarningAmber
            )
        }

        // Curated Official YouTube Story Channels
        if (filteredChannels.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filteredChannels, key = { it.id }) { ch ->
                    Card(
                        modifier = Modifier
                            .width(236.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onPlayYouTubeStory(YouTubeStoryDirectory.toPlayableEntity(ch)) }
                            .testTag("yt_story_channel_${ch.id}"),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(ch.language.flagEmoji)
                                Text(
                                    text = ch.audience.shortLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (ch.audience == StoryAudience.DAILY_NIGHT) WarningAmber else MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.weight(1f))
                                Icon(
                                    imageVector = Icons.Filled.Verified,
                                    contentDescription = "Official Channel",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Text(
                                text = ch.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = ch.tag,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = ch.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PlayArrow,
                                    contentDescription = "Play Story Channel",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = ch.sampleLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Latest Fetched RSS Story Episodes (when online)
        if (filteredEpisodes.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filteredEpisodes.take(16), key = { it.id }) { ep ->
                    Card(
                        modifier = Modifier
                            .width(210.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onPlayYouTubeStory(ep) }
                            .testTag("yt_story_ep_${ep.id}"),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                    ) {
                        Column {
                            if (ep.logoUrl.isNotBlank()) {
                                AsyncImage(
                                    model = ep.logoUrl,
                                    contentDescription = ep.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(108.dp)
                                )
                            }
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = ep.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${ep.flagEmoji} ${ep.creatorHandle} • ${ep.durationLabel}",
                                    style = MaterialTheme.typography.labelSmall,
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
