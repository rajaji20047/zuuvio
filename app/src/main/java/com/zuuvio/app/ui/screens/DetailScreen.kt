package com.zuuvio.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.filled.MoreHoriz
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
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
import com.zuuvio.app.data.reikai.Haptic
import com.zuuvio.app.data.reikai.StreamLang
import com.zuuvio.app.data.reikai.StreamRank
import com.zuuvio.app.data.reikai.YouTubeTrailer
import com.zuuvio.app.data.reikai.ZuuvioHaptics
import com.zuuvio.app.model.CastMember
import com.zuuvio.app.model.CustomCollection
import com.zuuvio.app.model.MediaItem
import com.zuuvio.app.model.MediaType
import com.zuuvio.app.model.StreamSource
import com.zuuvio.app.ui.components.ReikaiSectionHeader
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
    val view = LocalView.current
    val detail = state.detail
    var showStreamsSheet by remember { mutableStateOf(false) }
    var showCustomUrlDialog by remember { mutableStateOf(false) }
    var showCollectionDialog by remember { mutableStateOf(false) }
    var overviewExpanded by remember { mutableStateOf(false) }
    var compactEpisodes by remember { mutableStateOf(false) }
    var activeTrailerUrl by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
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
                contentPadding = PaddingValues(bottom = rememberNuvioSafeBottomPadding(36.dp)),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Reikai Hero Backdrop + Bottom-Start Typography + Glass Pills + Mini Poster Card
                item(key = "header") {
                    val bgColor = MaterialTheme.colorScheme.background
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(460.dp)
                    ) {
                        ZuuvioAsyncImage(
                            primaryUrl = item.backdropUrl ?: item.posterUrl,
                            fallbackUrl = item.posterUrl,
                            contentDescription = item.title,
                            contentScale = ContentScale.Crop,
                            alignment = if (item.backdropUrl != null) Alignment.Center else Alignment.TopCenter,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        0.0f to Color.Black.copy(alpha = 0.52f),
                                        0.28f to Color.Transparent,
                                        0.52f to bgColor.copy(alpha = 0.22f),
                                        0.76f to bgColor.copy(alpha = 0.78f),
                                        0.92f to bgColor.copy(alpha = 0.96f),
                                        1.0f to bgColor
                                    )
                                )
                        )

                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                                .padding(bottom = 10.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.type.label.uppercase(),
                                    color = Color.White.copy(alpha = 0.72f),
                                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 2.sp),
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = item.title,
                                    modifier = Modifier.padding(top = 6.dp),
                                    color = Color.White,
                                    style = MaterialTheme.typography.headlineLarge.copy(
                                        fontSize = 32.sp,
                                        lineHeight = 36.sp,
                                        letterSpacing = (-0.8).sp,
                                        shadow = Shadow(Color.Black.copy(alpha = 0.45f), Offset(0f, 3f), 16f)
                                    ),
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                                FlowRow(
                                    modifier = Modifier.padding(top = 12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    item.rating?.takeIf { it > 0.0 }?.let { r ->
                                        Surface(
                                            color = Color.White.copy(alpha = 0.14f),
                                            shape = CircleShape
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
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
                                    item.year?.takeIf { it.isNotBlank() }?.let { y ->
                                        DetailInfoPill(y)
                                    }
                                    detail.runtimeMinutes?.let { mins ->
                                        val h = mins / 60
                                        val m = mins % 60
                                        DetailInfoPill(if (h > 0) "${h}h ${m}m" else "${m}m")
                                    }
                                    detail.status?.takeIf { it.isNotBlank() }?.let { status ->
                                        DetailInfoPill(status, accentTint = true)
                                    }
                                }
                            }

                            if (item.backdropUrl != null && item.posterUrl != null) {
                                Box(
                                    modifier = Modifier
                                        .padding(start = 16.dp)
                                        .width(92.dp)
                                        .aspectRatio(2f / 3f)
                                        .shadow(20.dp, RoundedCornerShape(16.dp), ambientColor = Color.Black, spotColor = Color.Black)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(NuvioSurfaceElevated)
                                        .border(0.75.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(16.dp))
                                ) {
                                    ZuuvioAsyncImage(
                                        url = item.posterUrl,
                                        contentDescription = item.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }
                    }
                }

                // Reikai Expandable Action Row (54.dp White Play Pill + "..." Sliding Actions) + Secondary Pill + Synopsis + Genres
                item(key = "actions") {
                    Column(
                        modifier = Modifier.padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val secondaryActions = buildList {
                            add(
                                ReikaiDetailAction(
                                    label = if (isInWatchlist) "Saved" else "Save",
                                    icon = if (isInWatchlist) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                    active = isInWatchlist,
                                    onClick = { onToggleWatchlist(item) }
                                )
                            )
                            add(
                                ReikaiDetailAction(
                                    label = if (isWatched) "Watched" else "Mark Watched",
                                    icon = if (isWatched) Icons.Default.CheckCircle else Icons.Default.CheckCircleOutline,
                                    active = isWatched,
                                    onClick = { onToggleWatched(item.id) }
                                )
                            )
                            add(
                                ReikaiDetailAction(
                                    label = "Collections",
                                    icon = Icons.Default.CreateNewFolder,
                                    active = false,
                                    onClick = { showCollectionDialog = true }
                                )
                            )
                            detail.trailerUrl?.let { trailer ->
                                add(
                                    ReikaiDetailAction(
                                        label = "Trailer",
                                        icon = Icons.Default.SmartDisplay,
                                        active = activeTrailerUrl != null,
                                        onClick = {
                                            activeTrailerUrl = trailer
                                            onResolveTrailer(trailer)
                                        }
                                    )
                                )
                            }
                        }

                        ReikaiDetailActionRow(
                            primaryLabel = if (item.type == MediaType.SERIES) "Play S${state.selectedSeason}E1" else "Play",
                            onPrimary = {
                                ZuuvioHaptics.perform(view, Haptic.CLICK)
                                if (item.type == MediaType.SERIES && episodes.isNotEmpty()) {
                                    val firstEp = episodes.first()
                                    onFetchEpisodeStreams(firstEp.season, firstEp.number, firstEp.title)
                                } else {
                                    onFetchMovieStreams()
                                }
                                showStreamsSheet = true
                            },
                            actions = secondaryActions
                        )

                        if (item.overview.isNotBlank()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .animateContentSize()
                                    .clickable { overviewExpanded = !overviewExpanded }
                                    .padding(vertical = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = item.overview,
                                    style = MaterialTheme.typography.bodyMedium,
                                    lineHeight = 23.sp,
                                    color = Color.White.copy(alpha = 0.82f),
                                    maxLines = if (overviewExpanded) Int.MAX_VALUE else 4,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (item.overview.length > 150) {
                                    Text(
                                        text = if (overviewExpanded) "Show less" else "More",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }

                        if (item.genres.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                item.genres.take(6).forEach { genre ->
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .border(0.75.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                                            .padding(horizontal = 14.dp, vertical = 7.dp)
                                    ) {
                                        Text(
                                            text = genre,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Medium,
                                            color = Color.White.copy(alpha = 0.86f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Cast & Crew (Reikai SectionHeader)
                if (showCastRow && detail.cast.isNotEmpty()) {
                    item(key = "cast") {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            ReikaiSectionHeader(title = "Cast & Crew")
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

                // Seasons & Episodes (Reikai SectionHeader + List/Grid toggle)
                if (seasons.isNotEmpty()) {
                    item(key = "seasons_bar") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            ReikaiSectionHeader(
                                title = "Episodes",
                                subtitle = if (compactEpisodes) "List view" else "Compact grid",
                                onActionClick = { compactEpisodes = !compactEpisodes }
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
                                        label = { Text(if (seasonNum == 0) "Specials" else "Season $seasonNum") }
                                    )
                                }
                            }
                        }
                    }

                    if (compactEpisodes) {
                        item(key = "episodes_compact_grid") {
                            FlowRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                episodes.forEach { ep ->
                                    Surface(
                                        color = NuvioSurfaceElevated,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.1f)),
                                        modifier = Modifier
                                            .size(width = 56.dp, height = 44.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable {
                                                onFetchEpisodeStreams(ep.season, ep.number, ep.title)
                                                showStreamsSheet = true
                                            }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = ep.number.toString(),
                                                fontWeight = FontWeight.Bold,
                                                color = NuvioTextPrimary,
                                                fontSize = 14.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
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
                var hideCamStreams by remember(state.streams) { mutableStateOf(true) }
                var directOnlyStreams by remember(state.streams) { mutableStateOf(false) }
                var qualityRuleFilter by remember(state.streams) { mutableStateOf<String?>(null) }

                val hasTorrents = remember(state.streams) {
                    state.streams.any { it.isTorrent || it.url.startsWith("magnet:", true) }
                }
                val hasCam = remember(state.streams) {
                    state.streams.any { StreamRank.isCam(it) }
                }
                val availableQualities = remember(state.streams) {
                    state.streams.map { StreamRank.badges(it).qualityLabel }
                        .filter { it in setOf("4K", "2K", "1080p", "720p", "480p") }
                        .distinct()
                }

                // Compact Stream Rules Row (Hide CAM, Direct/Cached, Quality Rule)
                if (state.streams.isNotEmpty() && (hasCam || hasTorrents || availableQualities.size > 1)) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        if (hasCam) {
                            item(key = "rule_nocam") {
                                FilterChip(
                                    selected = hideCamStreams,
                                    onClick = { hideCamStreams = !hideCamStreams },
                                    shape = CircleShape,
                                    label = { Text("Hide CAM", fontSize = 11.sp, maxLines = 1, softWrap = false) }
                                )
                            }
                        }
                        if (hasTorrents) {
                            item(key = "rule_direct") {
                                FilterChip(
                                    selected = directOnlyStreams,
                                    onClick = { directOnlyStreams = !directOnlyStreams },
                                    shape = CircleShape,
                                    label = { Text("Direct / Cached", fontSize = 11.sp, maxLines = 1, softWrap = false) }
                                )
                            }
                        }
                        if (availableQualities.size > 1) {
                            availableQualities.forEach { q ->
                                item(key = "rule_q_$q") {
                                    FilterChip(
                                        selected = qualityRuleFilter == q,
                                        onClick = { qualityRuleFilter = if (qualityRuleFilter == q) null else q },
                                        shape = CircleShape,
                                        label = { Text(q, fontSize = 11.sp, maxLines = 1, softWrap = false) }
                                    )
                                }
                            }
                        }
                    }
                }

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
                        val bestStreamUrl = remember(state.streams) { state.streams.firstOrNull()?.url }
                        val visibleGroups = remember(
                            groupedByAddon,
                            selectedAddonFilter,
                            hideCamStreams,
                            directOnlyStreams,
                            qualityRuleFilter
                        ) {
                            val base = if (selectedAddonFilter == null) groupedByAddon
                            else groupedByAddon.filterKeys { it == selectedAddonFilter }
                            base.mapValues { (_, list) ->
                                list.filter { s ->
                                    val b = StreamRank.badges(s)
                                    val camOk = !hideCamStreams || !b.isCam
                                    val directOk = !directOnlyStreams || (!s.isTorrent && !s.url.startsWith("magnet:", true)) || b.isCached
                                    val qOk = qualityRuleFilter == null || b.qualityLabel == qualityRuleFilter
                                    camOk && directOk && qOk
                                }
                            }.filterValues { it.isNotEmpty() }
                        }
                        LazyColumn(
                            modifier = Modifier.height(355.dp),
                            contentPadding = PaddingValues(bottom = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (visibleGroups.isEmpty()) {
                                item(key = "filtered_empty") {
                                    Surface(
                                        color = NuvioSurfaceElevated,
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "No streams match the selected rule filters. Tap a filter above to show all.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = NuvioTextSecondary,
                                            modifier = Modifier.padding(16.dp)
                                        )
                                    }
                                }
                            } else visibleGroups.forEach { (addonName, addonStreams) ->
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
                                    val badgeMeta = StreamRank.badges(stream)
                                    val isBest = stream.url == bestStreamUrl
                                    val qColor = when (badgeMeta.qualityLabel) {
                                        "4K", "2K" -> Color(0xFFF5C518)
                                        "1080p" -> Color(0xFF38BDF8)
                                        "720p" -> Color(0xFF34D399)
                                        else -> MaterialTheme.colorScheme.primary
                                    }
                                    Surface(
                                        color = NuvioSurfaceElevated,
                                        shape = RoundedCornerShape(16.dp),
                                        border = BorderStroke(
                                            width = if (isBest) 1.25.dp else 0.75.dp,
                                            color = if (isBest) MaterialTheme.colorScheme.primary.copy(alpha = 0.68f) else Color.White.copy(alpha = 0.09f)
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(16.dp))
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
                                        Column(
                                            modifier = Modifier.padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            // Top row: Quality badge + Type/Rule pill + Best Match + Quick Actions
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    StreamSpecBadge(
                                                        text = badgeMeta.qualityLabel,
                                                        tint = qColor,
                                                        filled = true
                                                    )
                                                    when {
                                                        badgeMeta.isCam -> StreamSpecBadge("CAM", Color(0xFFFF5252), filled = false)
                                                        badgeMeta.isCached -> StreamSpecBadge("CACHED", Color(0xFF34D399), filled = false)
                                                        stream.isTorrent -> StreamSpecBadge("P2P", Color(0xFFFF9F0A), filled = false)
                                                        badgeMeta.isHls -> StreamSpecBadge("HLS", Color(0xFF64D2FF), filled = false)
                                                        stream.isExternal -> StreamSpecBadge("EXT", NuvioTextSecondary, filled = false)
                                                        else -> StreamSpecBadge("DIRECT", NuvioTextSecondary, filled = false)
                                                    }
                                                    if (isBest) {
                                                        StreamSpecBadge("BEST", MaterialTheme.colorScheme.primary, filled = false)
                                                    }
                                                }

                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                                ) {
                                                    if (!stream.isExternal && !stream.isTorrent) {
                                                        IconButton(
                                                            onClick = {
                                                                onDownloadStream(
                                                                    stream,
                                                                    detail!!.item,
                                                                    state.streamTargetSeason,
                                                                    state.streamTargetEpisode,
                                                                    state.streamTargetEpisodeTitle
                                                                )
                                                                showStreamsSheet = false
                                                            },
                                                            modifier = Modifier.size(32.dp)
                                                        ) {
                                                            Icon(Icons.Default.Download, contentDescription = "Download", tint = NuvioTextSecondary, modifier = Modifier.size(18.dp))
                                                        }
                                                    }
                                                    IconButton(
                                                        onClick = {
                                                            ExternalPlayer.open(
                                                                context,
                                                                stream.url,
                                                                detail?.item?.title ?: stream.title,
                                                                stream.headers,
                                                                stream.subtitles,
                                                                0L
                                                            )
                                                        },
                                                        modifier = Modifier.size(32.dp)
                                                    ) {
                                                        Icon(Icons.Default.OpenInNew, contentDescription = "External Player", tint = NuvioTextSecondary, modifier = Modifier.size(17.dp))
                                                    }
                                                    Icon(Icons.Default.PlayArrow, contentDescription = "Play", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                                }
                                            }

                                            // Release / Stream Title
                                            Text(
                                                text = stream.title.ifBlank { stream.addonName },
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                lineHeight = 18.sp,
                                                color = NuvioTextPrimary,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )

                                            // Bottom Spec Badges Row (Size, Codec/HDR, Audio, Seeders)
                                            val hasSpecs = badgeMeta.sizeLabel != null ||
                                                badgeMeta.videoTags.isNotEmpty() ||
                                                badgeMeta.audioTags.isNotEmpty() ||
                                                badgeMeta.seeds >= 0 ||
                                                stream.description.isNotBlank()
                                            if (hasSpecs) {
                                                FlowRow(
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    badgeMeta.sizeLabel?.let { sz ->
                                                        StreamSpecBadge(sz, Color.White.copy(alpha = 0.85f), filled = false)
                                                    }
                                                    badgeMeta.videoTags.forEach { vt ->
                                                        val vColor = if (vt == "DV" || vt == "HDR") Color(0xFFF5C518) else Color(0xFFA0A3B0)
                                                        StreamSpecBadge(vt, vColor, filled = false)
                                                    }
                                                    badgeMeta.audioTags.forEach { at ->
                                                        StreamSpecBadge(at, Color(0xFF64D2FF), filled = false)
                                                    }
                                                    if (badgeMeta.seeds >= 0) {
                                                        val sColor = if (badgeMeta.seeds >= 10) Color(0xFF34D399) else Color(0xFFFF9F0A)
                                                        StreamSpecBadge("${badgeMeta.seeds} seeds", sColor, filled = false)
                                                    }
                                                }
                                                if (stream.description.isNotBlank() && badgeMeta.sizeLabel == null && badgeMeta.videoTags.isEmpty()) {
                                                    Text(
                                                        text = stream.description,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = NuvioTextSecondary,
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

private data class ReikaiDetailAction(
    val label: String,
    val icon: ImageVector,
    val active: Boolean = false,
    val onClick: () -> Unit
)

@Composable
private fun DetailInfoPill(text: String, accentTint: Boolean = false) {
    val accent = MaterialTheme.colorScheme.primary
    Surface(
        color = if (accentTint) accent.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.12f),
        shape = CircleShape
    ) {
        Text(
            text = text,
            color = if (accentTint) accent else Color.White.copy(alpha = 0.90f),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun ReikaiDetailActionRow(
    primaryLabel: String,
    onPrimary: () -> Unit,
    actions: List<ReikaiDetailAction>,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val cs = MaterialTheme.colorScheme
    var expanded by remember { mutableStateOf(false) }
    val p by animateFloatAsState(
        targetValue = if (expanded) 1f else 0f,
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "detailActionExpand"
    )
    val btnHeight = 54.dp
    val gap = 10.dp

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(btnHeight),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(btnHeight)
                .clip(RoundedCornerShape(40.dp))
                .background(Color.White)
                .clickable(onClick = onPrimary),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = null,
                    tint = Color.Black,
                    modifier = Modifier.size(21.dp)
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    text = primaryLabel,
                    color = Color.Black,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleSmall,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (actions.isNotEmpty()) {
            Spacer(Modifier.width(gap))
            actions.forEach { a ->
                Box(
                    modifier = Modifier
                        .width(btnHeight * p)
                        .height(btnHeight)
                        .graphicsLayer { clip = true },
                    contentAlignment = Alignment.Center
                ) {
                    if (p > 0.02f) {
                        Box(
                            modifier = Modifier
                                .size(btnHeight)
                                .graphicsLayer {
                                    alpha = p
                                    val s = 0.86f + 0.14f * p
                                    scaleX = s
                                    scaleY = s
                                }
                                .clip(CircleShape)
                                .background(if (a.active) Color.White else cs.surfaceContainerHighest)
                                .clickable {
                                    ZuuvioHaptics.perform(view, Haptic.TICK)
                                    a.onClick()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = a.icon,
                                contentDescription = a.label,
                                tint = if (a.active) Color.Black else Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.width(gap * p))
            }

            Box(
                modifier = Modifier
                    .size(btnHeight)
                    .clip(CircleShape)
                    .background(if (expanded) Color.White else cs.surfaceContainerHighest)
                    .clickable {
                        ZuuvioHaptics.perform(view, Haptic.TICK)
                        expanded = !expanded
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.MoreHoriz,
                    contentDescription = "More actions",
                    tint = if (expanded) Color.Black else Color.White,
                    modifier = Modifier
                        .size(24.dp)
                        .graphicsLayer { rotationZ = 90f * p }
                )
            }
        }
    }
}

@Composable
private fun StreamSpecBadge(
    text: String,
    tint: Color,
    filled: Boolean
) {
    Surface(
        color = if (filled) tint.copy(alpha = 0.22f) else tint.copy(alpha = 0.11f),
        shape = RoundedCornerShape(7.dp),
        border = BorderStroke(0.6.dp, tint.copy(alpha = if (filled) 0.55f else 0.24f))
    ) {
        Text(
            text = text,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = tint,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}
