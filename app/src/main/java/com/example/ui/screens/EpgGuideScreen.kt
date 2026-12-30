package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.example.data.model.EpgProgramEntity
import com.example.ui.components.ChannelLogoBadge
import com.example.ui.components.CountrySelectorRail
import com.example.ui.theme.AmberGold
import com.example.ui.theme.LiveCrimson
import com.example.ui.viewmodel.OttMainUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EpgGuideScreen(
    state: OttMainUiState,
    isChannelRestricted: (ChannelEntity) -> Boolean,
    onWatchChannel: (ChannelEntity) -> Unit,
    onSelectCountry: (String) -> Unit,
    onRefreshXmltv: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val sharedScrollState = rememberScrollState()
    val nowMillis = remember { System.currentTimeMillis() }
    val slotDurationMs = 30 * 60 * 1000L
    val gridStartMillis = remember(nowMillis) { (nowMillis / slotDurationMs) * slotDurationMs - slotDurationMs }
    val pxPerMinuteDp = 3.6.dp
    val timeFormatter = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

    val programsByChannel = remember(state.epgPrograms) {
        state.epgPrograms.groupBy { it.channelId }
    }
    val guideChannels = remember(state.liveTvChannels, state.filters.selectedCountryCode) {
        if (state.filters.selectedCountryCode == "ALL") {
            state.liveTvChannels
        } else {
            state.liveTvChannels.filter {
                it.channel.countryCode.equals(state.filters.selectedCountryCode, ignoreCase = true)
            }
        }
    }
    val channelCountsByCountry = remember(state.liveTvChannels) {
        state.liveTvChannels.groupingBy { it.channel.countryCode.lowercase() }.eachCount()
    }

    var selectedProgramPair by remember { mutableStateOf<Pair<ChannelEntity, EpgProgramEntity>?>(null) }

    Column(modifier = modifier.fillMaxSize()) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f, fill = false)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "TV Guide (EPG)",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = state.epgSourceLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Text(
                    text = "Live schedules • Tap any program to preview or watch",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = onRefreshXmltv,
                    enabled = !state.isSyncingXmltv,
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                    modifier = Modifier.testTag("sync_xmltv_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (state.isSyncingXmltv) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Sync XMLTV",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = if (state.isSyncingXmltv) "Syncing..." else "Sync",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = LiveCrimson.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, LiveCrimson.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = null,
                            tint = LiveCrimson,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = timeFormatter.format(Date(nowMillis)),
                            style = MaterialTheme.typography.labelLarge,
                            color = LiveCrimson,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        CountrySelectorRail(
            countries = state.countries,
            selectedCode = state.filters.selectedCountryCode,
            channelCounts = channelCountsByCountry,
            onSelectCountry = onSelectCountry
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Timeline Header Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(126.dp)
                    .padding(horizontal = 12.dp)
            ) {
                Text(
                    text = "CHANNEL",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold
                )
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(sharedScrollState)
            ) {
                for (slot in 0 until 12) {
                    val slotTime = gridStartMillis + slot * slotDurationMs
                    val isCurrentSlot = nowMillis in slotTime until (slotTime + slotDurationMs)
                    Box(
                        modifier = Modifier
                            .width(pxPerMinuteDp * 30f)
                            .padding(horizontal = 6.dp)
                    ) {
                        Text(
                            text = if (isCurrentSlot) "NOW • ${timeFormatter.format(Date(slotTime))}" else timeFormatter.format(Date(slotTime)),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isCurrentSlot) LiveCrimson else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (isCurrentSlot) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .testTag("epg_channel_list"),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            items(
                items = guideChannels,
                key = { it.channel.id }
            ) { item ->
                val ch = item.channel
                val programs = programsByChannel[ch.id].orEmpty()
                val restricted = isChannelRestricted(ch)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(82.dp)
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Pinned Channel Column
                    Row(
                        modifier = Modifier
                            .width(126.dp)
                            .height(78.dp)
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                            .clickable { onWatchChannel(ch) }
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ChannelLogoBadge(logoUrl = ch.logoUrl, channelName = ch.name, size = 36.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = ch.name,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${ch.flagEmoji} ${ch.countryCode.uppercase()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (restricted) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = "Locked",
                                tint = AmberGold,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }

                    // Horizontally scrolling schedule cells
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(sharedScrollState)
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        programs.forEach { prog ->
                            val durationMins = ((prog.endTimeMillis - prog.startTimeMillis) / 60_000L)
                                .coerceIn(20L, 180L)
                            val isLiveNow = nowMillis in prog.startTimeMillis..prog.endTimeMillis
                            Surface(
                                modifier = Modifier
                                    .width(pxPerMinuteDp * durationMins.toFloat())
                                    .height(74.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { selectedProgramPair = ch to prog },
                                shape = RoundedCornerShape(12.dp),
                                color = if (isLiveNow) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainer
                                },
                                border = BorderStroke(
                                    width = if (isLiveNow) 1.5.dp else 1.dp,
                                    color = if (isLiveNow) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                )
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (isLiveNow) "● ON AIR" else timeFormatter.format(Date(prog.startTimeMillis)),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isLiveNow) LiveCrimson else MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = prog.rating,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = prog.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
            }
        }
    }

    selectedProgramPair?.let { (channel, program) ->
        ModalBottomSheet(
            onDismissRequest = { selectedProgramPair = null },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ChannelLogoBadge(logoUrl = channel.logoUrl, channelName = channel.name, size = 48.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = program.title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${channel.name} • ${timeFormatter.format(Date(program.startTimeMillis))} - ${timeFormatter.format(Date(program.endTimeMillis))} • ${program.rating}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    text = program.description,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Button(
                    onClick = {
                        selectedProgramPair = null
                        onWatchChannel(channel)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Watch ${channel.name} Live")
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}
