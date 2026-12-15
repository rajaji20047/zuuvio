package com.zuuvio.app.ui.screens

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zuuvio.app.data.reikai.DiscoveryFeeds
import com.zuuvio.app.model.MediaItem
import com.zuuvio.app.model.MediaType
import com.zuuvio.app.ui.components.MediaPosterCard
import com.zuuvio.app.ui.components.ReikaiSectionHeader
import com.zuuvio.app.ui.components.ReikaiTopBar
import com.zuuvio.app.ui.components.rememberNuvioSafeBottomPadding
import com.zuuvio.app.ui.theme.NuvioBorder
import com.zuuvio.app.ui.theme.NuvioPrimary
import com.zuuvio.app.ui.theme.NuvioSurface
import com.zuuvio.app.ui.theme.NuvioTextPrimary
import com.zuuvio.app.ui.theme.NuvioTextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    results: List<MediaItem>,
    watchedIds: Set<String>,
    isSearching: Boolean,
    onSearch: (String) -> Unit,
    onItemClick: (MediaItem) -> Unit,
    onItemLongClick: (MediaItem) -> Unit,
    onOpenLanguageFeed: (DiscoveryFeeds.LangFeed) -> Unit = {},
    onOpenGenreFeed: (DiscoveryFeeds.GenreFeed) -> Unit = {}
) {
    var query by remember { mutableStateOf("") }
    var filterType by remember { mutableStateOf<MediaType?>(null) }

    val filtered = remember(results, filterType) {
        if (filterType == null) results else results.filter { it.type == filterType }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ReikaiTopBar(title = "Discover")

        OutlinedTextField(
            value = query,
            onValueChange = {
                query = it
                if (it.length >= 2) onSearch(it)
            },
            placeholder = { Text("Movies, series, public-domain...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = {
                        query = ""
                        onSearch("")
                    }) {
                        Icon(Icons.Default.Clear, contentDescription = "Clear")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(20.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSearch(query) }),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
        )

        Row(
            modifier = Modifier.padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = filterType == null,
                onClick = { filterType = null },
                shape = CircleShape,
                label = { Text("All") }
            )
            FilterChip(
                selected = filterType == MediaType.MOVIE,
                onClick = { filterType = MediaType.MOVIE },
                shape = CircleShape,
                label = { Text("Movies") }
            )
            FilterChip(
                selected = filterType == MediaType.SERIES,
                onClick = { filterType = MediaType.SERIES },
                shape = CircleShape,
                label = { Text("Series") }
            )
        }

        Box(modifier = Modifier.fillMaxSize()) {
            when {
                isSearching -> {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                query.isBlank() -> {
                    LazyColumn(
                        contentPadding = PaddingValues(top = 6.dp, bottom = rememberNuvioSafeBottomPadding(104.dp)),
                        verticalArrangement = Arrangement.spacedBy(22.dp)
                    ) {
                        item(key = "lang_feeds") {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                ReikaiSectionHeader(title = "Regional & Language")
                                FlowRow(
                                    modifier = Modifier.padding(horizontal = 20.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    DiscoveryFeeds.languages.forEach { lang ->
                                        Surface(
                                            color = NuvioSurface,
                                            shape = CircleShape,
                                            border = BorderStroke(0.75.dp, NuvioBorder),
                                            modifier = Modifier.clickable { onOpenLanguageFeed(lang) }
                                        ) {
                                            Text(
                                                text = lang.name,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = NuvioTextPrimary,
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        item(key = "genre_feeds") {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                ReikaiSectionHeader(title = "Browse genres")
                                FlowRow(
                                    modifier = Modifier.padding(horizontal = 20.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    DiscoveryFeeds.movieGenres.forEach { genre ->
                                        Surface(
                                            color = NuvioSurface,
                                            shape = CircleShape,
                                            border = BorderStroke(0.75.dp, NuvioBorder),
                                            modifier = Modifier.clickable { onOpenGenreFeed(genre) }
                                        ) {
                                            Text(
                                                text = genre.name,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = NuvioTextPrimary,
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        item(key = "search_hint") {
                            Text(
                                text = "Tip: Search across TMDB, Stremio addons, and Internet Archive public-domain cinema.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = NuvioTextSecondary,
                                modifier = Modifier.padding(horizontal = 20.dp)
                            )
                        }
                    }
                }
                filtered.isEmpty() -> {
                    Text(
                        text = "No results found for \"$query\"",
                        style = MaterialTheme.typography.bodyMedium,
                        color = NuvioTextSecondary,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                else -> {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 110.dp),
                        contentPadding = PaddingValues(
                            start = 20.dp,
                            top = 6.dp,
                            end = 20.dp,
                            bottom = rememberNuvioSafeBottomPadding(104.dp)
                        ),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        items(filtered, key = { it.id }) { item ->
                            MediaPosterCard(
                                item = item,
                                isWatched = item.id in watchedIds,
                                onClick = { onItemClick(item) },
                                onLongClick = { onItemLongClick(item) }
                            )
                        }
                    }
                }
            }
        }
    }
}
