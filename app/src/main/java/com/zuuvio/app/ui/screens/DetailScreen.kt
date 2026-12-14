package com.zuuvio.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.zuuvio.app.R
import com.zuuvio.app.data.reikai.ExternalPlayer
import com.zuuvio.app.data.reikai.StreamLang
import com.zuuvio.app.data.reikai.StreamRank
import com.zuuvio.app.data.reikai.YouTubeTrailer
import com.zuuvio.app.model.CastMember
import com.zuuvio.app.model.CustomCollection
import com.zuuvio.app.model.MediaItem
import com.zuuvio.app.model.MediaType
import com.zuuvio.app.model.StreamSource
import com.zuuvio.app.ui.components.TagBadge
import com.zuuvio.app.ui.components.ZuuvioAsyncImage
import com.zuuvio.app.ui.components.nuvioTopSafePadding
import com.zuuvio.app.ui.components.rememberNuvioSafeBottomPadding
import com.zuuvio.app.ui.theme.NuvioAccentGold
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
    onDownloadStream: (StreamSource, MediaItem, season: Int?, episode: Int?, episodeTitle: String?) -> Unit,
    onFetchMovieStreamsWithLang: (StreamLang) -> Unit = { onFetchMovieStreams() },
    onFetchEpisodeStreamsWithLang: (Int, Int, String, StreamLang) -> Unit = { s, e, t, _ -> onFetchEpisodeStreams(s, e, t) },
    resolvedTrailer: YouTubeTrailer.Source? = null,
    isResolvingTrailer: Boolean = false,
    onResolveTrailer: (String) -> Unit = {},
    onClearTrailer: () -> Unit = {}
) {
    val context = LocalContext.current
    val detail = state.detail
    var showStreamsSheet by remember { mutableStateOf(false) }
    var showCustomUrlDialog by remember { mutableStateOf(false) }
    var showCollectionDialog by remember { mutableStateOf(false) }
    var overviewExpanded by remember { mutableStateOf(false) }
    var activeTrailerUrl by remember { mutableStateOf<String?>(null) }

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
                contentPadding = PaddingValues(bottom = rememberNuvioSafeBottomPadding(32.dp)),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Nuvio-inspired full-bleed hero backdrop + centered metadata
                item(key = "header") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(445.dp)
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
                                        0.0f to Color.Black.copy(alpha = 0.5f),
                                        0.28f to Color.Transparent,
                                        0.62f to Color.Black.copy(alpha = 0.55f),
                                        0.85f to NuvioBg.copy(alpha = 0.9f),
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
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.headlineLarge.copy(fontSize = 30.sp),
                                fontWeight = FontWeight.ExtraBold,
                                color = NuvioTextPrimary,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                item.rating?.let { r ->
                                    Surface(
                                        color = Color.White.copy(alpha = 0.12f),
                                        shape = RoundedCornerShape(7.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                        ) {
                                            Image(
                                                painter = painterResource(id = R.drawable.rating_imdb),
                                                contentDescription = "IMDb",
                                                modifier = Modifier.height(12.dp),
                                                contentScale = ContentScale.Fit
                                            )
                                            Text(
                                                text = String.format(Locale.US, "%.1f", r),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White
                                            )
                                        }
                                    }
                                }
                                val meta = buildList {
                                    add(item.type.label)
                                    item.year?.let { add(it) }
                                    detail.runtimeMinutes?.let { mins ->
                                        val h = mins / 60
                                        val m = mins % 60
                                        add(if (h > 0) "${h}h ${m}m" else "${m}m")
                                    }
                                }
                                Text(
                                    text = meta.joinToString("  •  "),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = NuvioTextPrimary.copy(alpha = 0.88f)
                                )
                            }

                            if (item.genres.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    item.genres.take(4).forEach { TagBadge(it) }
                                }
                            }
                        }
                    }
                }

                // Nuvio-style Action Buttons + Expandable Synopsis (unified 20.dp padding)
                item(key = "actions") {
                    Column(
                        modifier = Modifier.padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = if (item.type == MediaType.SERIES) "Play S${state.selectedSeason}E1" else "Play",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            DetailCircleAction(
                                icon = if (isInWatchlist) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                contentDescription = "Watchlist",
                                active = isInWatchlist,
                                onClick = { onToggleWatchlist(item) }
                            )

                            DetailCircleAction(
                                icon = if (isWatched) Icons.Default.CheckCircle else Icons.Default.CheckCircleOutline,
                                contentDescription = "Mark Watched",
                                active = isWatched,
                                onClick = { onToggleWatched(item.id) }
                            )

                            DetailCircleAction(
                                icon = Icons.Default.CreateNewFolder,
                                contentDescription = "Collections",
                                active = false,
                                onClick = { showCollectionDialog = true }
                            )

                            detail.trailerUrl?.let { trailer ->
                                DetailCircleAction(
                                    icon = Icons.Default.SmartDisplay,
                                    contentDescription = "Trailer",
                                    active = activeTrailerUrl != null,
                                    onClick = {
                                        activeTrailerUrl = trailer
                                        onResolveTrailer(trailer)
                                    }
                                )
                            }
                        }

                        if (item.overview.isNotBlank()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .animateContentSize()
                                    .clickable { overviewExpanded = !overviewExpanded },
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = item.overview,
                                    style = MaterialTheme.typography.bodyMedium,
                                    lineHeight = 21.sp,
                                    color = NuvioTextSecondary,
                                    maxLines = if (overviewExpanded) Int.MAX_VALUE else 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (item.overview.length > 130) {
                                    Text(
                                        text = if (overviewExpanded) "Show less" else "More",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }

                // Cast & Crew (20.dp padding)
                if (showCastRow && detail.cast.isNotEmpty()) {
                    item(key = "cast") {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = "Cast & Crew",
                                style = MaterialTheme.typography.titleLarge,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = NuvioTextPrimary,
                                modifier = Modifier.padding(horizontal = 20.dp)
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                items(detail.cast, key = { "${it.name}_${it.character}" }) { member ->
                                    Column(
                                        modifier = Modifier
                                            .width(78.dp)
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
                                                .border(0.75.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                                        )
                                        Text(
                                            text = member.name,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = NuvioTextPrimary,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (member.character.isNotBlank()) {
                                            Text(
                                                text = member.character,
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

                // Seasons & Episodes (20.dp padding)
                if (seasons.isNotEmpty()) {
                    item(key = "seasons_bar") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Episodes",
                                style = MaterialTheme.typography.titleLarge,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = NuvioTextPrimary,
                                modifier = Modifier.padding(horizontal = 20.dp)
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 20.dp),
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
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.08f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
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
                                        .size(width = 128.dp, height = 72.dp)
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
                                            .background(Color.Black.copy(alpha = 0.62f)),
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
                                        text = "S${ep.season}E${ep.number}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = ep.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontSize = 14.sp,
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

        // Compact floating back button aligned with 20.dp layout grid
        Surface(
            color = Color.Black.copy(alpha = 0.56f),
            shape = CircleShape,
            border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.16f)),
            modifier = Modifier
                .nuvioTopSafePadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .size(40.dp)
                .clip(CircleShape)
                .clickable(onClick = onBack)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = NuvioTextPrimary, modifier = Modifier.size(20.dp))
            }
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
                    .padding(horizontal = 20.dp, vertical = 8.dp),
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

                val groupedByAddon = remember(state.streams) {
                    state.streams.groupBy { it.addonName.ifBlank { "Source" } }
                }
                var selectedAddonFilter by remember(state.streams) { mutableStateOf<String?>(null) }

                // Addon Filter Chips (All + per-addon counts)
                if (groupedByAddon.isNotEmpty()) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 2.dp, bottom = 4.dp)
                    ) {
                        item(key = "all_addons") {
                            FilterChip(
                                selected = selectedAddonFilter == null,
                                onClick = { selectedAddonFilter = null },
                                shape = CircleShape,
                                label = {
                                    Text(
                                        text = "All (${state.streams.size})",
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            )
                        }
                        groupedByAddon.forEach { (addonName, list) ->
                            item(key = "addon_$addonName") {
                                FilterChip(
                                    selected = selectedAddonFilter == addonName,
                                    onClick = {
                                        selectedAddonFilter = if (selectedAddonFilter == addonName) null else addonName
                                    },
                                    shape = CircleShape,
                                    label = {
                                        Text(
                                            text = "$addonName (${list.size})",
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                )
                            }
                        }
                    }
                }

                when {
                    state.isLoadingStreams || !state.autoResolveStatus.isNullOrBlank() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                val statusMsg = state.autoResolveStatus ?: "Searching Stremio, CloudStream & JS scrapers..."
                                Text(statusMsg, style = MaterialTheme.typography.labelMedium, color = NuvioTextSecondary)
                            }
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
                                    text = "No streams returned",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = NuvioTextPrimary
                                )
                                Text(
                                    text = "Install Stremio addons, CloudStream (.cs3), or JS scrapers in Profile → Sources, or tap 'Direct URL' above.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = NuvioTextSecondary
                                )
                            }
                        }
                    }
                    else -> {
                        val visibleGroups = remember(groupedByAddon, selectedAddonFilter) {
                            if (selectedAddonFilter == null) groupedByAddon
                            else groupedByAddon.filterKeys { it == selectedAddonFilter }
                        }
                        LazyColumn(
                            modifier = Modifier.height(340.dp),
                            contentPadding = PaddingValues(bottom = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            visibleGroups.forEach { (addonName, addonStreams) ->
                                item(key = "hdr_$addonName") {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 6.dp, bottom = 2.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .width(3.5.dp)
                                                    .height(15.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.primary)
                                            )
                                            Text(
                                                text = addonName,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = NuvioTextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Surface(
                                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                            shape = CircleShape
                                        ) {
                                            Text(
                                                text = "${addonStreams.size}",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                items(addonStreams) { stream ->
                                    val seeds = StreamRank.seeders(stream)
                                    Surface(
                                        color = NuvioSurfaceElevated,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .border(0.75.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
                                            .clickable {
                                                if (stream.isExternal || useExternalPlayer) {
                                                    ExternalPlayer.open(
                                                        context,
                                                        stream.url,
                                                        detail?.item?.title ?: stream.title,
                                                        stream.headers,
                                                        stream.subtitles,
                                                        0L
                                                    )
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
                                                    text = if (stream.isTorrent) "${stream.quality} P2P" else stream.quality,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = NuvioSecondary,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                                )
                                            }
                                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(
                                                    text = stream.title.ifBlank { stream.addonName },
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = NuvioTextPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                val extraInfo = buildString {
                                                    if (seeds >= 0) append("$seeds seeds")
                                                    if (stream.description.isNotBlank()) {
                                                        if (isNotEmpty()) append(" • ")
                                                        append(stream.description)
                                                    }
                                                }.ifBlank { stream.addonName }
                                                Text(
                                                    text = extraInfo,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = NuvioTextSecondary,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            if (!stream.isExternal && !stream.isTorrent) {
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
                                                ExternalPlayer.open(
                                                    context,
                                                    stream.url,
                                                    detail?.item?.title ?: stream.title,
                                                    stream.headers,
                                                    stream.subtitles,
                                                    0L
                                                )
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

    if (activeTrailerUrl != null) {
        val rawUrl = activeTrailerUrl!!
        AlertDialog(
            onDismissRequest = {
                activeTrailerUrl = null
                onClearTrailer()
            },
            title = { Text("Trailer") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    when {
                        isResolvingTrailer -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f)
                                    .background(Color.Black, RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            }
                        }
                        resolvedTrailer != null -> {
                            val trailerPlayer = remember(resolvedTrailer.url) {
                                ExoPlayer.Builder(context).build().apply {
                                    setMediaItem(androidx.media3.common.MediaItem.fromUri(resolvedTrailer.url))
                                    playWhenReady = true
                                    prepare()
                                }
                            }
                            DisposableEffect(trailerPlayer) {
                                onDispose { trailerPlayer.release() }
                            }
                            AndroidView(
                                factory = { ctx ->
                                    PlayerView(ctx).apply {
                                        player = trailerPlayer
                                        useController = true
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                        }
                        else -> {
                            Text(
                                text = "Could not extract direct trailer stream. You can open it in YouTube instead.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = NuvioTextSecondary
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(rawUrl)))
                    activeTrailerUrl = null
                    onClearTrailer()
                }) { Text("Open YouTube") }
            },
            dismissButton = {
                TextButton(onClick = {
                    activeTrailerUrl = null
                    onClearTrailer()
                }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun DetailCircleAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    active: Boolean,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.24f) else NuvioSurfaceElevated)
            .border(0.75.dp, Color.White.copy(alpha = 0.14f), CircleShape)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (active) MaterialTheme.colorScheme.primary else NuvioTextPrimary,
            modifier = Modifier.size(20.dp)
        )
    }
}
