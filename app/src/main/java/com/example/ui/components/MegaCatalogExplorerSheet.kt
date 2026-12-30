package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ChannelEntity
import com.example.data.model.ChannelWithPrograms
import com.example.data.model.DecadeEraFilter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MegaCatalogExplorerSheet(
    title: String,
    items: List<ChannelWithPrograms>,
    initialEra: DecadeEraFilter = DecadeEraFilter.ALL,
    archiveGenreForLoadMore: String? = null,
    isChannelRestricted: (ChannelEntity) -> Boolean,
    onItemClick: (ChannelEntity) -> Unit,
    onToggleFavorite: (ChannelEntity) -> Unit,
    onLoadMoreArchive: ((genre: String, page: Int) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedEra by rememberSaveable { mutableStateOf(initialEra) }
    var nextArchivePage by rememberSaveable { mutableIntStateOf(2) }
    var displayLimit by remember(items, searchQuery, selectedEra) { mutableIntStateOf(250) }

    val filtered = remember(items, searchQuery, selectedEra) {
        val q = searchQuery.trim()
        items.filter { item ->
            val ch = item.channel
            val eraOk = selectedEra.matches(ch.releaseYear, ch.name, ch.description, ch.genresCsv)
            val queryOk = q.isBlank() ||
                ch.name.contains(q, ignoreCase = true) ||
                ch.category.contains(q, ignoreCase = true) ||
                ch.language.contains(q, ignoreCase = true) ||
                ch.genresCsv.contains(q, ignoreCase = true) ||
                ch.countryName.contains(q, ignoreCase = true)
            eraOk && queryOk
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp)
                .testTag("mega_catalog_explorer_sheet"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Showing ${filtered.size} of ${items.size} verified titles",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Close explorer")
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                placeholder = { Text("Filter inside $title...") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("explorer_search_input")
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(DecadeEraFilter.entries) { era ->
                    FilterChip(
                        selected = selectedEra == era,
                        onClick = { selectedEra = era },
                        label = { Text(era.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.testTag("explorer_era_${era.name.lowercase()}")
                    )
                }
            }

            if (filtered.isEmpty()) {
                EmptyStatePanel(
                    title = "No matching titles",
                    subtitle = "Clear search text or switch back to All Eras.",
                    actionLabel = "Reset Filters",
                    onAction = {
                        searchQuery = ""
                        selectedEra = DecadeEraFilter.ALL
                    }
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 8.dp)
                ) {
                    val shown = filtered.take(displayLimit)
                    items(shown, key = { "exp_${it.channel.id}" }) { item ->
                        ChannelListCard(
                            item = item,
                            isRestricted = isChannelRestricted(item.channel),
                            onClick = { onItemClick(item.channel) },
                            onFavoriteClick = { onToggleFavorite(item.channel) }
                        )
                    }
                    if (filtered.size > shown.size) {
                        item {
                            Spacer(Modifier.height(4.dp))
                            OutlinedButton(
                                onClick = { displayLimit += 250 },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("explorer_show_more_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Show 250 More (${filtered.size - shown.size} remaining)")
                            }
                        }
                    }
                    if (!archiveGenreForLoadMore.isNullOrBlank() && onLoadMoreArchive != null) {
                        item {
                            Spacer(Modifier.height(4.dp))
                            OutlinedButton(
                                onClick = {
                                    onLoadMoreArchive(archiveGenreForLoadMore, nextArchivePage)
                                    nextArchivePage += 1
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("explorer_load_more_archive_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CloudDownload,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Load More $archiveGenreForLoadMore Classics (Page $nextArchivePage)")
                            }
                        }
                    }
                }
            }
        }
    }
}
