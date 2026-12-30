package com.zuuvio.app.ui.screens

import android.app.DownloadManager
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zuuvio.app.data.local.DownloadHelper
import com.zuuvio.app.data.local.DownloadStatusInfo
import com.zuuvio.app.model.DownloadEntry
import com.zuuvio.app.model.MediaItem
import com.zuuvio.app.model.ProfileLibraryState
import com.zuuvio.app.model.UserProfile
import com.zuuvio.app.model.WatchProgress
import com.zuuvio.app.ui.components.MediaPosterCard
import com.zuuvio.app.ui.components.ReikaiGlassCircleIconButton
import com.zuuvio.app.ui.components.ReikaiTopBar
import com.zuuvio.app.ui.components.ZuuvioAsyncImage
import com.zuuvio.app.ui.components.rememberNuvioSafeBottomPadding
import com.zuuvio.app.ui.theme.NuvioBorder
import com.zuuvio.app.ui.theme.NuvioSecondary
import com.zuuvio.app.ui.theme.NuvioSurface
import com.zuuvio.app.ui.theme.NuvioTextPrimary
import com.zuuvio.app.ui.theme.NuvioTextSecondary
import kotlinx.coroutines.delay

@Composable
fun LibraryScreen(
    activeProfile: UserProfile,
    library: ProfileLibraryState,
    onItemClick: (MediaItem) -> Unit,
    onItemLongClick: (MediaItem) -> Unit,
    onResumeProgress: (WatchProgress) -> Unit,
    onRemoveProgress: (String) -> Unit,
    onCreateCollection: (name: String, emoji: String) -> Unit,
    onDeleteCollection: (String) -> Unit,
    onPlayDownload: (DownloadEntry, String) -> Unit,
    onRemoveDownload: (Long) -> Unit
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var showNewCollectionDialog by remember { mutableStateOf(false) }

    // Poll Android DownloadManager statuses while Downloads tab is visible
    var downloadStatuses by remember { mutableStateOf<Map<Long, DownloadStatusInfo>>(emptyMap()) }
    LaunchedEffect(selectedTab, library.downloads) {
        if (selectedTab == 2 && library.downloads.isNotEmpty()) {
            while (true) {
                downloadStatuses = library.downloads.associate { entry ->
                    entry.downloadId to DownloadHelper.queryDownloadStatus(context, entry.downloadId)
                }
                delay(2000L)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        ReikaiTopBar(
            title = "Library",
            trailingContent = {
                ReikaiGlassCircleIconButton(onClick = { showNewCollectionDialog = true }) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "New Collection",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        )

        val tabs = listOf(
            "Watchlist (${library.watchlist.size})",
            "Collections (${library.collections.size})",
            "Downloads (${library.downloads.size})",
            "History (${library.continueWatching.size})"
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(tabs.size) { idx ->
                val sel = selectedTab == idx
                val accent = MaterialTheme.colorScheme.primary
                Surface(
                    color = if (sel) accent else NuvioSurface,
                    shape = CircleShape,
                    border = if (sel) null else BorderStroke(0.75.dp, NuvioBorder),
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { selectedTab = idx }
                ) {
                    Text(
                        text = tabs[idx],
                        color = if (sel) {
                            if (accent.luminance() > 0.55f) Color.Black else Color.White
                        } else NuvioTextSecondary,
                        fontSize = 13.sp,
                        fontWeight = if (sel) FontWeight.Bold else FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                    )
                }
            }
        }

        when (selectedTab) {
            // 0: Watchlist
            0 -> {
                if (library.watchlist.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("No saved titles yet", color = NuvioTextSecondary)
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 110.dp),
                        contentPadding = PaddingValues(
                            start = 20.dp,
                            top = 16.dp,
                            end = 20.dp,
                            bottom = rememberNuvioSafeBottomPadding(104.dp)
                        ),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        items(library.watchlist, key = { it.id }) { item ->
                            MediaPosterCard(
                                item = item,
                                isWatched = item.id in library.watchedIds,
                                onClick = { onItemClick(item) },
                                onLongClick = { onItemLongClick(item) }
                            )
                        }
                    }
                }
            }

            // 1: Custom Collections
            1 -> {
                LazyColumn(
                    contentPadding = PaddingValues(
                        start = 20.dp,
                        top = 16.dp,
                        end = 20.dp,
                        bottom = rememberNuvioSafeBottomPadding(104.dp)
                    ),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        OutlinedButton(
                            onClick = { showNewCollectionDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("New Collection")
                        }
                    }

                    if (library.collections.isEmpty()) {
                        item {
                            Text(
                                text = "Create collections (e.g. Weekend, Anime, Sci-Fi) and add titles from any Detail page.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = NuvioTextSecondary
                            )
                        }
                    } else {
                        items(library.collections, key = { it.id }) { col ->
                            Surface(
                                color = NuvioSurface,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.08f)),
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
                                            text = "${col.emoji} ${col.name} (${col.items.size})",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = NuvioTextPrimary
                                        )
                                        IconButton(onClick = { onDeleteCollection(col.id) }, modifier = Modifier.size(30.dp)) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = NuvioTextSecondary)
                                        }
                                    }

                                    if (col.items.isEmpty()) {
                                        Text("Empty collection — add titles from Detail screen", style = MaterialTheme.typography.labelMedium, color = NuvioTextSecondary)
                                    } else {
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            items(col.items, key = { "${col.id}_${it.id}" }) { item ->
                                                MediaPosterCard(
                                                    item = item,
                                                    isWatched = item.id in library.watchedIds,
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
                }
            }

            // 2: Offline Downloads
            2 -> {
                if (library.downloads.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("No downloads yet — tap Download on any stream", color = NuvioTextSecondary)
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(
                            start = 20.dp,
                            top = 16.dp,
                            end = 20.dp,
                            bottom = rememberNuvioSafeBottomPadding(104.dp)
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(library.downloads, key = { it.downloadId }) { entry ->
                            val status = downloadStatuses[entry.downloadId]
                            val isReady = status?.statusCode == DownloadManager.STATUS_SUCCESSFUL && !status.localUri.isNullOrBlank()
                            Surface(
                                color = NuvioSurface,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.08f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        val playUri = if (isReady) status!!.localUri!! else entry.url
                                        onPlayDownload(entry, playUri)
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    ZuuvioAsyncImage(
                                        primaryUrl = entry.backdropUrl ?: entry.posterUrl,
                                        fallbackUrl = entry.posterUrl,
                                        contentDescription = entry.title,
                                        fallbackTitle = entry.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(width = 96.dp, height = 58.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                    )
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(entry.title, style = MaterialTheme.typography.titleMedium, color = NuvioTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            text = "${entry.subtitle} • ${status?.statusLabel ?: "Checking..."}".trim(),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (isReady) NuvioSecondary else NuvioTextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (status?.statusCode == DownloadManager.STATUS_RUNNING) {
                                            LinearProgressIndicator(
                                                progress = { status.progressPercent / 100f },
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                    }
                                    IconButton(onClick = {
                                        val playUri = if (isReady) status!!.localUri!! else entry.url
                                        onPlayDownload(entry, playUri)
                                    }) {
                                        Icon(Icons.Default.PlayArrow, contentDescription = "Play", tint = MaterialTheme.colorScheme.primary)
                                    }
                                    IconButton(onClick = { onRemoveDownload(entry.downloadId) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = NuvioTextSecondary)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3: History
            else -> {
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
                            bottom = rememberNuvioSafeBottomPadding(104.dp)
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(library.continueWatching, key = { "${it.mediaId}_${it.season}_${it.episode}" }) { progress ->
                            Surface(
                                color = NuvioSurface,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.08f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onResumeProgress(progress) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    ZuuvioAsyncImage(
                                        primaryUrl = progress.backdropUrl ?: progress.posterUrl,
                                        fallbackUrl = progress.posterUrl,
                                        contentDescription = progress.title,
                                        fallbackTitle = progress.title,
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
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                    IconButton(onClick = { onResumeProgress(progress) }) {
                                        Icon(Icons.Default.PlayArrow, contentDescription = "Resume", tint = MaterialTheme.colorScheme.primary)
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

    if (showNewCollectionDialog) {
        var name by remember { mutableStateOf("") }
        var emoji by remember { mutableStateOf("🎬") }
        AlertDialog(
            onDismissRequest = { showNewCollectionDialog = false },
            title = { Text("New Collection") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Collection Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("🎬", "🔥", "🍿", "👾", "💖", "📁").forEach { e ->
                            Surface(
                                color = if (emoji == e) MaterialTheme.colorScheme.primary.copy(alpha = 0.25f) else NuvioSurface,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .size(38.dp)
                                    .clickable { emoji = e }
                            ) {
                                Box(contentAlignment = Alignment.Center) { Text(e) }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateCollection(name, emoji)
                        showNewCollectionDialog = false
                    }
                ) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewCollectionDialog = false }) { Text("Cancel") }
            }
        )
    }
}
