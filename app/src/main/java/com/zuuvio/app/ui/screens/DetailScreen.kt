package com.zuuvio.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SmartDisplay
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.zuuvio.app.model.CastMember
import com.zuuvio.app.model.CustomCollection
import com.zuuvio.app.model.MediaItem
import com.zuuvio.app.model.MediaType
import com.zuuvio.app.model.StreamSource
import com.zuuvio.app.ui.components.TagBadge
import com.zuuvio.app.ui.components.ZuuvioAsyncImage
import com.zuuvio.app.ui.components.nuvioTopSafePadding
import com.zuuvio.app.ui.components.rememberNuvioSafeBottomPadding
import com.zuuvio.app.ui.theme.NuvioBg
import com.zuuvio.app.ui.theme.NuvioSecondary
import com.zuuvio.app.ui.theme.NuvioSurface
import com.zuuvio.app.ui.theme.NuvioSurfaceElevated
import com.zuuvio.app.ui.theme.NuvioTextPrimary
import com.zuuvio.app.ui.theme.NuvioTextSecondary
import com.zuuvio.app.ui.viewmodel.DetailUiState
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DetailScreen(
    state: DetailUiState,
    isInWatchlist: Boolean,
    isWatched: Boolean,
    collections: List<CustomCollection>,
    useExternalPlayer: Boolean,
    showCastRow: Boolean = true,
    onBack: () -> Unit,
    onToggleWatchlist: (MediaItem) -> Unit,
    onToggleWatched: (String) -> Unit,
    onToggleInCollection: (collectionId: String, MediaItem) -> Unit,
    onCreateCollection: (name: String, emoji: String) -> Unit,
    onCastClick: (CastMember) -> Unit,
    onSelectSeason: (Int) -> Unit,
    onFetchMovieStreams: () -> Unit,
    onFetchEpisodeStreams: (season: Int, episode: Int, title: String) -> Unit,
    onPlayStream: (StreamSource) -> Unit,
    onDownloadStream: (StreamSource, MediaItem, season: Int?, episode: Int?, episodeTitle: String?) -> Unit
) {
    val context = LocalContext.current
    val detail = state.detail
    var showStreamsSheet by remember { mutableStateOf(false) }
    var showCustomUrlDialog by remember { mutableStateOf(false) }
    var showCollectionDialog by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NuvioBg)
    ) {
        if (detail == null) {
            CircularProgressIndicator(
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.align(Alignment.Center)
            )
        } else {
            val item = detail.item
            val seasons = detail.episodesBySeason.keys.sorted()
            val episodes = detail.episodesBySeason[state.selectedSeason].orEmpty()

            LazyColumn(
                contentPadding = PaddingValues(bottom = rememberNuvioSafeBottomPadding(28.dp)),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                item(key = "header") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(410.dp)
                    ) {
                        ZuuvioAsyncImage(
                            primaryUrl = item.backdropUrl ?: item.posterUrl,
                            fallbackUrl = item.posterUrl,
                            contentDescription = item.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        0.0f to Color.Black.copy(alpha = 0.45f),
                                        0.4f to Color.Transparent,
                                        0.72f to NuvioBg.copy(alpha = 0.8f),
                                        1.0f to NuvioBg
                                    )
                                )
                        )

                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.headlineLarge.copy(fontSize = 28.sp),
                                fontWeight = FontWeight.ExtraBold,
                                color = NuvioTextPrimary,
                                textAlign = TextAlign.Center
                            )

                            val meta = buildList {
                                add(item.type.label)
                                item.year?.let { add(it) }
                                detail.runtimeMinutes?.let { add("${it}m") }
                                item.rating?.let { add("★ ${String.format(Locale.US, "%.1f", it)}") }
                            }
                            Text(
                                text = meta.joinToString("  •  "),
                                style = MaterialTheme.typography.labelMedium,
                                color = NuvioTextSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                item(key = "actions") {
                    Column(
                        modifier = Modifier.padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = {
                                    if (item.type == MediaType.SERIES && episodes.isNotEmpty()) {
                                        val firstEp = episodes.first()
                                        onFetchEpisodeStreams(firstEp.season, firstEp.number, firstEp.title)
                                    } else {
                                        onFetchMovieStreams()
                                    }
                                    showStreamsSheet = true
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White,
                                    contentColor = Color.Black
                                ),
                                shape = CircleShape,
                                contentPadding = PaddingValues(vertical = 13.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    if (item.type == MediaType.SERIES) "Find Streams" else "Play",
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            IconButton(
                                onClick = { onToggleWatchlist(item) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(NuvioSurfaceElevated)
                                    .border(0.75.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                            ) {
                                Icon(
                                    imageVector = if (isInWatchlist) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                    contentDescription = "Watchlist",
                                    tint = NuvioTextPrimary
                                )
                            }

                            IconButton(
                                onClick = { onToggleWatched(item.id) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(if (isWatched) MaterialTheme.colorScheme.primary.copy(alpha = 0.25f) else NuvioSurfaceElevated)
                                    .border(0.75.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                            ) {
                                Icon(
                                    imageVector = if (isWatched) Icons.Default.CheckCircle else Icons.Default.CheckCircleOutline,
                                    contentDescription = "Mark Watched",
                                    tint = if (isWatched) MaterialTheme.colorScheme.primary else NuvioTextPrimary
                                )
                            }

                            IconButton(
                                onClick = { showCollectionDialog = true },
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(NuvioSurfaceElevated)
                                    .border(0.75.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CreateNewFolder,
                                    contentDescription = "Collections",
                                    tint = NuvioTextPrimary
                                )
                            }

                            detail.trailerUrl?.let { trailer ->
                                IconButton(
                                    onClick = {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(trailer)))
                                    },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(NuvioSurfaceElevated)
                                        .border(0.75.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                                ) {
                                    Icon(Icons.Default.SmartDisplay, contentDescription = "Trailer", tint = NuvioTextPrimary)
                                }
                            }
                        }

                        if (item.genres.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                item.genres.forEach { TagBadge(it) }
                            }
                        }

                        if (item.overview.isNotBlank()) {
                            Text(
                                text = item.overview,
                                style = MaterialTheme.typography.bodyMedium,
                                color = NuvioTextSecondary
                            )
                        }
                    }
                }

                if (showCastRow && detail.cast.isNotEmpty()) {
                    item(key = "cast") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Cast & Crew",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = NuvioTextPrimary,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(detail.cast, key = { "${it.name}_${it.character}" }) { member ->
                                    Column(
                                        modifier = Modifier
                                            .width(84.dp)
                                            .clickable { onCastClick(member) },
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        AsyncImage(
                                            model = member.profileUrl,
                                            contentDescription = member.name,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(66.dp)
                                                .clip(CircleShape)
                                                .background(NuvioSurfaceElevated)
                                                .border(0.75.dp, Color.White.copy(alpha = 0.12f), CircleShape)
                                        )
                                        Text(
                                            text = member.name,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = NuvioTextPrimary,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (member.character.isNotBlank()) {
                                            Text(
                                                text = member.character,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontSize = 10.sp,
                                                color = NuvioTextSecondary,
                                                textAlign = TextAlign.Center,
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

                if (seasons.isNotEmpty()) {
                    item(key = "seasons_bar") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Episodes",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = NuvioTextPrimary,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(seasons, key = { it }) { seasonNum ->
                                    FilterChip(
                                        selected = seasonNum == state.selectedSeason,
                                        onClick = { onSelectSeason(seasonNum) },
                                        shape = CircleShape,
                                        label = { Text("Season $seasonNum") }
                                    )
                                }
                            }
                        }
                    }

                    items(episodes, key = { it.id }) { ep ->
                        Surface(
                            color = NuvioSurface,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .border(0.75.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
                                .clickable {
                                    onFetchEpisodeStreams(ep.season, ep.number, ep.title)
                                    showStreamsSheet = true
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(width = 118.dp, height = 68.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(NuvioSurfaceElevated)
                                ) {
                                    ZuuvioAsyncImage(
                                        primaryUrl = ep.thumbnailUrl ?: item.backdropUrl,
                                        fallbackUrl = item.posterUrl,
                                        contentDescription = ep.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.Center)
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.6f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    }
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = "${ep.number}. ${ep.title}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = NuvioTextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (ep.overview.isNotBlank()) {
                                        Text(
                                            text = ep.overview,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = NuvioTextSecondary,
                                            maxLines = 2,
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

        IconButton(
            onClick = onBack,
            modifier = Modifier
                .nuvioTopSafePadding()
                .padding(12.dp)
                .size(40.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.55f))
                .border(0.75.dp, Color.White.copy(alpha = 0.2f), CircleShape)
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = NuvioTextPrimary)
        }
    }

    if (showStreamsSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showStreamsSheet = false },
            sheetState = sheetState,
            containerColor = NuvioSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Select Source",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = NuvioTextPrimary
                        )
                        Text(
                            text = state.streamTargetLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = NuvioTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    TextButton(onClick = { showCustomUrlDialog = true }) {
                        Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Direct URL")
                    }
                }

                when {
                    state.isLoadingStreams -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    state.streams.isEmpty() -> {
                        Surface(
                            color = NuvioSurfaceElevated,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "No addon streams returned",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = NuvioTextPrimary
                                )
                                Text(
                                    text = "Install a Stremio-compatible stream addon in Settings → Addons, or tap 'Direct URL' above to play an MP4 / HLS (.m3u8) / LAN stream.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = NuvioTextSecondary
                                )
                            }
                        }
                    }
                    else -> {
                        LazyColumn(
                            modifier = Modifier.height(340.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(state.streams) { stream ->
                                Surface(
                                    color = NuvioSurfaceElevated,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(0.75.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
                                        .clickable {
                                            if (stream.isExternal || useExternalPlayer) {
                                                val intent = Intent(Intent.ACTION_VIEW).apply {
                                                    setDataAndType(Uri.parse(stream.url), "video/*")
                                                }
                                                context.startActivity(Intent.createChooser(intent, "Open stream with"))
                                            } else {
                                                showStreamsSheet = false
                                                onPlayStream(stream)
                                            }
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                text = stream.quality,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = NuvioSecondary,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = stream.title.ifBlank { stream.addonName },
                                                style = MaterialTheme.typography.titleMedium,
                                                color = NuvioTextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${stream.addonName} • ${stream.description}".trim(),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = NuvioTextSecondary,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (!stream.isExternal) {
                                            IconButton(onClick = {
                                                onDownloadStream(
                                                    stream,
                                                    detail!!.item,
                                                    state.streamTargetSeason,
                                                    state.streamTargetEpisode,
                                                    state.streamTargetEpisodeTitle
                                                )
                                                showStreamsSheet = false
                                            }) {
                                                Icon(Icons.Default.Download, contentDescription = "Download", tint = NuvioTextSecondary)
                                            }
                                        }
                                        IconButton(onClick = {
                                            val intent = Intent(Intent.ACTION_VIEW).apply {
                                                setDataAndType(Uri.parse(stream.url), "video/*")
                                            }
                                            context.startActivity(Intent.createChooser(intent, "Open in External Player"))
                                        }) {
                                            Icon(Icons.Default.OpenInNew, contentDescription = "External Player", tint = NuvioTextSecondary)
                                        }
                                        Icon(Icons.Default.PlayArrow, contentDescription = "Play", tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.navigationBarsPadding().height(16.dp))
            }
        }
    }

    if (showCustomUrlDialog) {
        var customUrl by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCustomUrlDialog = false },
            title = { Text("Play Direct Stream URL") },
            text = {
                OutlinedTextField(
                    value = customUrl,
                    onValueChange = { customUrl = it },
                    label = { Text("https://... (.mp4 / .m3u8)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (customUrl.isNotBlank()) {
                            showCustomUrlDialog = false
                            showStreamsSheet = false
                            onPlayStream(
                                StreamSource(
                                    title = "Direct Stream",
                                    url = customUrl.trim(),
                                    addonName = "Direct URL",
                                    quality = "Custom"
                                )
                            )
                        }
                    }
                ) {
                    Text("Play")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomUrlDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showCollectionDialog && detail != null) {
        var newColName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCollectionDialog = false },
            title = { Text("Add to Collection") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (collections.isEmpty()) {
                        Text("No collections yet — create one below:", color = NuvioTextSecondary)
                    } else {
                        collections.forEach { col ->
                            val inCol = col.items.any { it.id == detail.item.id }
                            Surface(
                                color = if (inCol) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f) else NuvioSurfaceElevated,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onToggleInCollection(col.id, detail.item) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("${col.emoji} ${col.name}", color = NuvioTextPrimary)
                                    Text(if (inCol) "Saved" else "Add", color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = newColName,
                            onValueChange = { newColName = it },
                            label = { Text("New collection") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                if (newColName.isNotBlank()) {
                                    onCreateCollection(newColName, "🎬")
                                    newColName = ""
                                }
                            }
                        ) {
                            Text("Add")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCollectionDialog = false }) { Text("Done") }
            }
        )
    }
}
