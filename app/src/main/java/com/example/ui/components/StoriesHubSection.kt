package com.example.ui.components

import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.NightlightRound
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.model.StoryAudience
import com.example.data.model.StoryCatalog
import com.example.data.model.StoryEntry
import com.example.data.model.StoryLanguage
import com.example.ui.theme.PureWhite
import com.example.ui.theme.WarningAmber
import java.util.Locale

private enum class ReaderPaperTheme(
    val label: String,
    val background: Color,
    val surface: Color,
    val text: Color,
    val mutedText: Color,
    val accent: Color
) {
    MIDNIGHT(
        label = "Midnight",
        background = Color(0xFF0A0D1A),
        surface = Color(0xFF141A31),
        text = Color(0xFFEBEFF8),
        mutedText = Color(0xFFA7B2D0),
        accent = Color(0xFFFFC978)
    ),
    WARM_SEPIA(
        label = "Warm Night",
        background = Color(0xFF1C1612),
        surface = Color(0xFF282019),
        text = Color(0xFFF3E7D3),
        mutedText = Color(0xFFCBB89D),
        accent = Color(0xFFE8B064)
    ),
    SOFT_IVORY(
        label = "Daylight",
        background = Color(0xFFF8F4EC),
        surface = Color(0xFFEEE6D8),
        text = Color(0xFF211E1B),
        mutedText = Color(0xFF5D564E),
        accent = Color(0xFF6B4EFF)
    )
}

fun LazyGridScope.storiesHubItems(
    columns: Int,
    adaptiveGridCols: Int,
    allStories: List<StoryEntry>,
    selectedLanguage: StoryLanguage,
    onSelectLanguage: (StoryLanguage) -> Unit,
    selectedAudience: StoryAudience,
    onSelectAudience: (StoryAudience) -> Unit,
    storyQuery: String,
    onStoryQueryChange: (String) -> Unit,
    favoritesOnly: Boolean,
    onToggleFavoritesOnly: () -> Unit,
    favoriteStoryIds: Set<String>,
    onToggleFavoriteStory: (String) -> Unit,
    onOpenStory: (StoryEntry, Boolean) -> Unit,
    liveYouTubeStoryItems: List<com.example.data.model.ChannelEntity> = emptyList(),
    onPlayYouTubeStory: (com.example.data.model.ChannelEntity) -> Unit = {},
    onStartNightWindDown: (Int) -> Unit = {}
) {
    val languageCounts = StoryCatalog.countByLanguage(allStories)
    val audienceCounts = StoryCatalog.countByAudience(allStories, selectedLanguage)
    val dailyNightPick = StoryCatalog.selectDailyNightStory(language = selectedLanguage)
    val filteredStories = StoryCatalog.filterStories(
        language = selectedLanguage,
        audience = selectedAudience,
        query = storyQuery,
        favoriteOnly = favoritesOnly,
        favoriteIds = favoriteStoryIds
    )

    // 1. Tonight's High-End Daily Night Story Hero Banner
    item(span = { GridItemSpan(columns) }, key = "stories_daily_night_hero") {
        val isNightFav = dailyNightPick.id in favoriteStoryIds
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(22.dp))
                .clickable { onOpenStory(dailyNightPick, false) }
                .testTag("daily_night_story_hero"),
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.42f)),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF10152B))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            listOf(
                                Color(0xFF0B1024),
                                Color(0xFF1B193D),
                                Color(0xFF2B1E3E)
                            )
                        )
                    )
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = WarningAmber.copy(alpha = 0.18f),
                            border = BorderStroke(0.75.dp, WarningAmber.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.NightlightRound,
                                    contentDescription = null,
                                    tint = WarningAmber,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "DAILY NIGHT STORY • ${dailyNightPick.language.flagEmoji} ${dailyNightPick.language.shortLabel.uppercase()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = WarningAmber
                                )
                            }
                        }
                        IconButton(
                            onClick = { onToggleFavoriteStory(dailyNightPick.id) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("daily_night_favorite_button")
                        ) {
                            Icon(
                                imageVector = if (isNightFav) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                contentDescription = if (isNightFav) "Remove story bookmark" else "Bookmark story",
                                tint = if (isNightFav) WarningAmber else PureWhite.copy(alpha = 0.8f)
                            )
                        }
                    }

                    Text(
                        text = dailyNightPick.title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite
                    )
                    Text(
                        text = dailyNightPick.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = PureWhite.copy(alpha = 0.82f)
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = PureWhite.copy(alpha = 0.08f)
                    ) {
                        Text(
                            text = "\"${dailyNightPick.moral}\" • ${dailyNightPick.readMinutes} min read",
                            style = MaterialTheme.typography.bodySmall,
                            fontStyle = FontStyle.Italic,
                            color = Color(0xFFFFDFB0),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { onOpenStory(dailyNightPick, false) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("read_daily_night_story_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = WarningAmber,
                                contentColor = Color(0xFF1A1205)
                            )
                        ) {
                            Icon(Icons.Default.AutoStories, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Read Tonight's Tale", fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { onOpenStory(dailyNightPick, true) },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("listen_daily_night_story_button"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.45f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = PureWhite)
                        ) {
                            Icon(Icons.Default.VolumeUp, contentDescription = "Listen", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Listen", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }

    // 1b. YouTube Video & Night Audio Stories Strip (Nepali, Hindi, English — Kids & All-Age Night Editions)
    item(span = { GridItemSpan(columns) }, key = "stories_youtube_strip") {
        YouTubeStoriesStrip(
            selectedLanguage = selectedLanguage,
            selectedAudience = selectedAudience,
            liveStoryItems = liveYouTubeStoryItems,
            onPlayYouTubeStory = onPlayYouTubeStory,
            onStartNightWindDown = onStartNightWindDown
        )
    }

    // 2. Language Filters + Reader Type Filters + Search
    item(span = { GridItemSpan(columns) }, key = "stories_controls") {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = storyQuery,
                    onValueChange = onStoryQueryChange,
                    singleLine = true,
                    placeholder = { Text("Search Hindi, Nepali & English stories...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (storyQuery.isNotBlank()) {
                            IconButton(onClick = { onStoryQueryChange("") }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("story_search_input")
                )
                FilterChip(
                    selected = favoritesOnly,
                    onClick = onToggleFavoritesOnly,
                    leadingIcon = {
                        Icon(
                            imageVector = if (favoritesOnly) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text("Saved (${favoriteStoryIds.size})") },
                    modifier = Modifier.testTag("story_saved_filter_chip")
                )
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(StoryLanguage.entries, key = { "sl_${it.name}" }) { lang ->
                    val count = languageCounts[lang] ?: 0
                    FilterChip(
                        selected = selectedLanguage == lang,
                        onClick = { onSelectLanguage(lang) },
                        label = { Text("${lang.flagEmoji} ${lang.label} ($count)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.testTag("story_lang_${lang.name.lowercase()}")
                    )
                }
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(StoryAudience.entries, key = { "sa_${it.name}" }) { audience ->
                    val count = audienceCounts[audience] ?: 0
                    val icon = when (audience) {
                        StoryAudience.ALL -> Icons.Default.AutoStories
                        StoryAudience.KIDS -> Icons.Default.ChildCare
                        StoryAudience.GENERAL -> Icons.Default.MenuBook
                        StoryAudience.DAILY_NIGHT -> Icons.Default.Bedtime
                    }
                    FilterChip(
                        selected = selectedAudience == audience,
                        onClick = { onSelectAudience(audience) },
                        leadingIcon = {
                            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(15.dp))
                        },
                        label = { Text("${audience.label} ($count)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondary,
                            selectedLabelColor = MaterialTheme.colorScheme.onSecondary
                        ),
                        modifier = Modifier.testTag("story_audience_${audience.name.lowercase()}")
                    )
                }
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoStories,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${selectedAudience.label} • ${filteredStories.size} Stories Ready Offline",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = selectedAudience.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    // 3. Stories Grid
    if (filteredStories.isEmpty()) {
        item(span = { GridItemSpan(columns) }, key = "stories_empty") {
            EmptyStatePanel(
                title = "No matching stories found",
                subtitle = "Reset search, language, or Saved filter to view all Hindi, English & Nepali stories.",
                actionLabel = "Show All Stories",
                onAction = {
                    onSelectLanguage(StoryLanguage.ALL)
                    onSelectAudience(StoryAudience.ALL)
                    onStoryQueryChange("")
                    if (favoritesOnly) onToggleFavoritesOnly()
                }
            )
        }
    } else {
        val storyRows = filteredStories.chunked(adaptiveGridCols)
        items(
            items = storyRows,
            key = { row -> "story_row_${selectedLanguage.name}_${selectedAudience.name}_${row.joinToString("_") { it.id }}" },
            span = { GridItemSpan(columns) }
        ) { rowItems ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                rowItems.forEach { story ->
                    Box(modifier = Modifier.weight(1f)) {
                        StoryCardTile(
                            story = story,
                            isFavorite = story.id in favoriteStoryIds,
                            onRead = { onOpenStory(story, false) },
                            onListen = { onOpenStory(story, true) },
                            onToggleFavorite = { onToggleFavoriteStory(story.id) }
                        )
                    }
                }
                repeat(adaptiveGridCols - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
fun StoryCardTile(
    story: StoryEntry,
    isFavorite: Boolean,
    onRead: () -> Unit,
    onListen: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isNight = story.audience == StoryAudience.DAILY_NIGHT
    val accent = when (story.audience) {
        StoryAudience.KIDS -> MaterialTheme.colorScheme.tertiary
        StoryAudience.DAILY_NIGHT -> WarningAmber
        else -> MaterialTheme.colorScheme.primary
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onRead)
            .testTag("story_card_${story.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isNight) {
                MaterialTheme.colorScheme.surfaceContainerHigh
            } else {
                MaterialTheme.colorScheme.surfaceContainer
            }
        ),
        border = BorderStroke(0.75.dp, accent.copy(alpha = if (isNight) 0.45f else 0.28f))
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
                Surface(
                    shape = RoundedCornerShape(50),
                    color = accent.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = "${story.language.flagEmoji} ${story.language.shortLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("story_bookmark_${story.id}")
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                        contentDescription = if (isFavorite) "Remove bookmark" else "Bookmark story",
                        tint = if (isFavorite) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Text(
                text = story.moodTag,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = story.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = story.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${story.readMinutes} min",
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        onClick = onListen,
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.VolumeUp,
                                contentDescription = "Listen to ${story.title}",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Surface(
                        onClick = onRead,
                        shape = RoundedCornerShape(50),
                        color = accent.copy(alpha = 0.2f),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text(
                            text = "Read",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StoryReaderDialog(
    story: StoryEntry,
    autoStartAudio: Boolean,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var paperTheme by remember(story.id) {
        mutableStateOf(
            if (story.audience == StoryAudience.DAILY_NIGHT) ReaderPaperTheme.MIDNIGHT
            else ReaderPaperTheme.WARM_SEPIA
        )
    }
    var fontScaleSp by remember { mutableIntStateOf(18) }
    var speechRate by remember { mutableFloatStateOf(0.9f) }
    var isSpeaking by remember { mutableStateOf(false) }
    var isPaused by remember { mutableStateOf(false) }
    var activeParagraphIndex by remember { mutableIntStateOf(-1) }
    var pausedParagraphIndex by remember { mutableIntStateOf(0) }
    var ttsStatusMessage by remember { mutableStateOf<String?>(null) }
    var ttsReady by remember { mutableStateOf(false) }
    var ttsEngine by remember { mutableStateOf<TextToSpeech?>(null) }

    fun speakAllFrom(index: Int) {
        val tts = ttsEngine ?: return
        if (!ttsReady) return
        tts.stop()
        tts.setSpeechRate(speechRate)
        isSpeaking = true
        isPaused = false
        for (idx in index until story.paragraphs.size) {
            val queueMode = if (idx == index) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            val params = Bundle()
            tts.speak(story.paragraphs[idx], queueMode, params, "p_$idx")
        }
    }

    DisposableEffect(story.id) {
        var instance: TextToSpeech? = null
        instance = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val engine = instance ?: return@TextToSpeech
                val locale = when (story.language) {
                    StoryLanguage.HINDI -> Locale("hi", "IN")
                    StoryLanguage.NEPALI -> Locale("ne", "NP")
                    else -> Locale.US
                }
                val res = engine.setLanguage(locale)
                if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                    if (story.language == StoryLanguage.NEPALI) {
                        // Graceful fallback to Hindi Devanagari voice when Nepali voice pack isn't installed locally
                        engine.setLanguage(Locale("hi", "IN"))
                        ttsStatusMessage = "Using clearest available Devanagari narration voice on this device."
                    } else {
                        ttsStatusMessage = "Voice pack unavailable on this device; reading text mode is ready."
                    }
                }
                engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        val idx = utteranceId?.removePrefix("p_")?.toIntOrNull() ?: return
                        activeParagraphIndex = idx
                    }

                    override fun onDone(utteranceId: String?) {
                        val idx = utteranceId?.removePrefix("p_")?.toIntOrNull() ?: return
                        if (idx == story.paragraphs.lastIndex) {
                            isSpeaking = false
                            activeParagraphIndex = -1
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        isSpeaking = false
                    }
                })
                ttsReady = true
                if (autoStartAudio) {
                    speakAllFrom(0)
                }
            } else {
                ttsStatusMessage = "Device voice narration unavailable; enjoy quiet reading."
            }
        }
        ttsEngine = instance
        onDispose {
            runCatching {
                instance?.stop()
                instance?.shutdown()
            }
            ttsEngine = null
            ttsReady = false
            isSpeaking = false
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, ttsEngine) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                runCatching { ttsEngine?.stop() }
                isSpeaking = false
                activeParagraphIndex = -1
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .testTag("story_reader_dialog"),
            color = paperTheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                // Top Reader Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(paperTheme.surface)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("story_reader_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close Story Reader",
                            tint = paperTheme.text
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "${story.language.flagEmoji} ${story.language.shortLabel} • ${story.audience.shortLabel}",
                            style = MaterialTheme.typography.labelMedium,
                            color = paperTheme.accent,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = story.authorNote,
                            style = MaterialTheme.typography.labelSmall,
                            color = paperTheme.mutedText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("story_reader_bookmark_button")
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = "Bookmark Story",
                            tint = if (isFavorite) paperTheme.accent else paperTheme.text
                        )
                    }
                }

                // Controls Strip: Voice Narration + Paper Mode + Text Size
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(paperTheme.surface.copy(alpha = 0.72f))
                        .padding(vertical = 8.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Button(
                                onClick = {
                                    if (isSpeaking) {
                                        pausedParagraphIndex = activeParagraphIndex.coerceAtLeast(0)
                                        ttsEngine?.stop()
                                        isSpeaking = false
                                        isPaused = true
                                    } else if (isPaused) {
                                        speakAllFrom(pausedParagraphIndex)
                                    } else {
                                        speakAllFrom(0)
                                    }
                                },
                                enabled = ttsReady,
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = paperTheme.accent,
                                    contentColor = Color(0xFF14100B)
                                ),
                                modifier = Modifier.testTag("story_reader_tts_button")
                            ) {
                                Icon(
                                    imageVector = when {
                                        isSpeaking -> Icons.Default.Pause
                                        isPaused -> Icons.Default.PlayArrow
                                        else -> Icons.Default.RecordVoiceOver
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = when {
                                        isSpeaking -> "Pause Voice"
                                        isPaused -> "Resume Voice"
                                        else -> "Listen Aloud"
                                    },
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (isSpeaking || isPaused) {
                                OutlinedButton(
                                    onClick = {
                                        ttsEngine?.stop()
                                        isSpeaking = false
                                        isPaused = false
                                        activeParagraphIndex = -1
                                        pausedParagraphIndex = 0
                                    },
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier.testTag("story_reader_stop_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Stop,
                                        contentDescription = "Stop voice",
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                    item {
                        FilterChip(
                            selected = speechRate < 0.9f,
                            onClick = {
                                speechRate = if (speechRate < 0.9f) 1.0f else 0.82f
                                if (isSpeaking) speakAllFrom(activeParagraphIndex.coerceAtLeast(0))
                            },
                            label = { Text(if (speechRate < 0.9f) "Calm 0.8x" else "1.0x Speed") }
                        )
                    }
                    items(ReaderPaperTheme.entries, key = { it.name }) { themeOption ->
                        FilterChip(
                            selected = paperTheme == themeOption,
                            onClick = { paperTheme = themeOption },
                            label = { Text(themeOption.label) }
                        )
                    }
                    item {
                        FilterChip(
                            selected = false,
                            onClick = {
                                fontScaleSp = when (fontScaleSp) {
                                    16 -> 18
                                    18 -> 21
                                    else -> 16
                                }
                            },
                            label = { Text("Text ${fontScaleSp}pt") }
                        )
                    }
                }

                // Story Content Scroll Area
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 22.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    ttsStatusMessage?.let { msg ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = paperTheme.surface
                        ) {
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.labelSmall,
                                color = paperTheme.mutedText,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }

                    Text(
                        text = story.title,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = paperTheme.text
                    )
                    Text(
                        text = "${story.subtitle} • ${story.readMinutes} min",
                        style = MaterialTheme.typography.bodyMedium,
                        color = paperTheme.mutedText
                    )

                    HorizontalDivider(color = paperTheme.accent.copy(alpha = 0.35f))

                    story.paragraphs.forEachIndexed { idx, para ->
                        val isActivePara = idx == activeParagraphIndex && isSpeaking
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isActivePara) paperTheme.accent.copy(alpha = 0.14f) else Color.Transparent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = ttsReady) { speakAllFrom(idx) }
                        ) {
                            Text(
                                text = para,
                                fontSize = fontScaleSp.sp,
                                lineHeight = (fontScaleSp * 1.58f).sp,
                                color = paperTheme.text,
                                modifier = Modifier.padding(
                                    horizontal = if (isActivePara) 12.dp else 0.dp,
                                    vertical = if (isActivePara) 10.dp else 2.dp
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = paperTheme.surface,
                        border = BorderStroke(1.dp, paperTheme.accent.copy(alpha = 0.4f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(paperTheme.accent)
                                )
                                Text(
                                    text = "Takeaway & Moral",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = paperTheme.accent
                                )
                            }
                            Text(
                                text = story.moral,
                                style = MaterialTheme.typography.bodyLarge,
                                fontStyle = FontStyle.Italic,
                                color = paperTheme.text
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}
