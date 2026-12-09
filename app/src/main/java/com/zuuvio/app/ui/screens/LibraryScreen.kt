package com.zuuvio.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.zuuvio.app.model.MediaItem
import com.zuuvio.app.model.ProfileLibraryState
import com.zuuvio.app.model.UserProfile
import com.zuuvio.app.model.WatchProgress
import com.zuuvio.app.ui.components.MediaPosterCard
import com.zuuvio.app.ui.components.nuvioTopSafePadding
import com.zuuvio.app.ui.components.rememberNuvioSafeBottomPadding
import com.zuuvio.app.ui.theme.NuvioBg
import com.zuuvio.app.ui.theme.NuvioPrimary
import com.zuuvio.app.ui.theme.NuvioSurface
import com.zuuvio.app.ui.theme.NuvioTextPrimary
import com.zuuvio.app.ui.theme.NuvioTextSecondary

@Composable
fun LibraryScreen(
    activeProfile: UserProfile,
    library: ProfileLibraryState,
    onItemClick: (MediaItem) -> Unit,
    onResumeProgress: (WatchProgress) -> Unit,
    onRemoveProgress: (String) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NuvioBg)
            .nuvioTopSafePadding()
            .padding(top = 12.dp)
    ) {
        Text(
            text = "${activeProfile.avatarEmoji} ${activeProfile.name}'s Library",
            style = MaterialTheme.typography.headlineMedium,
            color = NuvioTextPrimary,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
        )

        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = NuvioBg,
            contentColor = NuvioPrimary
        ) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Watchlist (${library.watchlist.size})") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("History (${library.continueWatching.size})") })
        }

        if (selectedTab == 0) {
            if (library.watchlist.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No saved titles yet", color = NuvioTextSecondary)
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 112.dp),
                    contentPadding = PaddingValues(
                        start = 20.dp,
                        top = 16.dp,
                        end = 20.dp,
                        bottom = rememberNuvioSafeBottomPadding(96.dp)
                    ),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(library.watchlist, key = { it.id }) { item ->
                        MediaPosterCard(item = item, onClick = { onItemClick(item) })
                    }
                }
            }
        } else {
            if (library.continueWatching.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No playback history yet", color = NuvioTextSecondary)
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(
                        start = 20.dp,
                        top = 16.dp,
                        end = 20.dp,
                        bottom = rememberNuvioSafeBottomPadding(96.dp)
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(library.continueWatching, key = { "${it.mediaId}_${it.season}_${it.episode}" }) { progress ->
                        Surface(
                            color = NuvioSurface,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onResumeProgress(progress) }
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                AsyncImage(
                                    model = progress.backdropUrl ?: progress.posterUrl,
                                    contentDescription = progress.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(width = 104.dp, height = 62.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = progress.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = NuvioTextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val sub = if (progress.season != null && progress.episode != null) {
                                        "S${progress.season}:E${progress.episode} ${progress.episodeTitle.orEmpty()}"
                                    } else {
                                        "${(progress.progressFraction * 100).toInt()}% watched"
                                    }
                                    Text(
                                        text = sub.trim(),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = NuvioTextSecondary,
                                        maxLines = 1
                                    )
                                    LinearProgressIndicator(
                                        progress = { progress.progressFraction },
                                        color = NuvioPrimary,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                IconButton(onClick = { onResumeProgress(progress) }) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = "Resume", tint = NuvioPrimary)
                                }
                                IconButton(onClick = { onRemoveProgress(progress.mediaId) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Remove", tint = NuvioTextSecondary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
