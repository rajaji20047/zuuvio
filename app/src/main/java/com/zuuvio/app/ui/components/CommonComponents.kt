package com.zuuvio.app.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.zuuvio.app.model.CardStyle
import com.zuuvio.app.model.CatalogRow
import com.zuuvio.app.model.HeroStyle
import com.zuuvio.app.model.MediaItem
import com.zuuvio.app.model.UserProfile
import com.zuuvio.app.model.WatchProgress
import com.zuuvio.app.ui.theme.NuvioAccentGold
import com.zuuvio.app.ui.theme.NuvioBg
import com.zuuvio.app.ui.theme.NuvioBorder
import com.zuuvio.app.ui.theme.NuvioSurface
import com.zuuvio.app.ui.theme.NuvioSurfaceElevated
import com.zuuvio.app.ui.theme.NuvioTextPrimary
import com.zuuvio.app.ui.theme.NuvioTextSecondary
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
fun rememberNuvioSafeBottomPadding(extraBottom: Dp = 88.dp): Dp {
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    return navBottom + extraBottom
}

@Composable
fun Modifier.nuvioTopSafePadding(): Modifier =
    this.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
        .padding(top = 4.dp)

@Composable
fun ZuuvioAsyncImage(
    primaryUrl: String?,
    fallbackUrl: String? = null,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    fallbackTitle: String? = null
) {
    val candidates = remember(primaryUrl, fallbackUrl) {
        buildList {
            fun addWithMirrors(url: String?) {
                if (url.isNullOrBlank()) return
                val clean = url.trim().replace("http://images.metahub.space", "https://images.metahub.space")
                add(clean)
                if ("images.metahub.space" in clean) {
                    add(clean.replace("images.metahub.space", "live.metahub.space"))
                } else if ("live.metahub.space" in clean) {
                    add(clean.replace("live.metahub.space", "images.metahub.space"))
                }
            }
            addWithMirrors(primaryUrl)
            addWithMirrors(fallbackUrl)
        }.distinct()
    }

    var candidateIndex by remember(candidates) { mutableIntStateOf(0) }
    val activeUrl = candidates.getOrNull(candidateIndex)

    Box(modifier = modifier.background(NuvioSurface)) {
        if (!fallbackTitle.isNullOrBlank()) {
            Text(
                text = fallbackTitle,
                style = MaterialTheme.typography.labelMedium,
                color = NuvioTextSecondary.copy(alpha = 0.65f),
                textAlign = TextAlign.Center,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(10.dp)
            )
        }
        if (activeUrl != null) {
            AsyncImage(
                model = activeUrl,
                contentDescription = contentDescription,
                contentScale = contentScale,
                onError = {
                    if (candidateIndex + 1 < candidates.size) {
                        candidateIndex++
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun HeroSpotlightCarousel(
    items: List<MediaItem>,
    watchlistIds: Set<String>,
    showRatings: Boolean,
    heroStyle: HeroStyle = HeroStyle.FULL_BLEED,
    showOverview: Boolean = true,
    onItemClick: (MediaItem) -> Unit,
    onToggleWatchlist: (MediaItem) -> Unit,
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) return
    val heroItems = items.take(6)
    val pagerState = rememberPagerState(pageCount = { heroItems.size })
    val isCardStyle = heroStyle == HeroStyle.CARD
    val statusTop = WindowInsets.safeDrawing.only(WindowInsetsSides.Top).asPaddingValues().calculateTopPadding()

    LaunchedEffect(heroItems.size) {
        if (heroItems.size > 1) {
            while (true) {
                delay(7500L)
                val next = (pagerState.currentPage + 1) % heroItems.size
                pagerState.animateScrollToPage(next)
            }
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (isCardStyle) Modifier.padding(top = statusTop + 62.dp, start = 20.dp, end = 20.dp)
                    else Modifier
                )
                .height(if (isCardStyle) 430.dp else 490.dp)
                .clip(
                    if (isCardStyle) RoundedCornerShape(24.dp)
                    else RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)
                )
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                val item = heroItems[page]
                val isInWatchlist = item.id in watchlistIds

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable { onItemClick(item) }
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
                                    0.0f to Color.Black.copy(alpha = 0.55f),
                                    0.35f to Color.Transparent,
                                    0.65f to NuvioBg.copy(alpha = 0.72f),
                                    1.0f to NuvioBg
                                )
                            )
                    )

                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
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

                        val metaParts = buildList {
                            add(item.type.label)
                            item.year?.let { add(it) }
                            if (item.genres.isNotEmpty()) add(item.genres.take(2).joinToString(", "))
                            if (showRatings) item.rating?.let { add("★ ${String.format(Locale.US, "%.1f", it)}") }
                        }
                        if (metaParts.isNotEmpty()) {
                            Text(
                                text = metaParts.joinToString("  •  "),
                                style = MaterialTheme.typography.labelMedium,
                                color = NuvioTextSecondary,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (showOverview && item.overview.isNotBlank()) {
                            Text(
                                text = item.overview,
                                style = MaterialTheme.typography.bodyMedium,
                                color = NuvioTextSecondary.copy(alpha = 0.9f),
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(top = 6.dp)
                        ) {
                            Button(
                                onClick = { onItemClick(item) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White,
                                    contentColor = Color.Black
                                ),
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Play", fontWeight = FontWeight.Bold)
                            }

                            IconButton(
                                onClick = { onToggleWatchlist(item) },
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.14f))
                                    .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                            ) {
                                Icon(
                                    imageVector = if (isInWatchlist) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                    contentDescription = "Watchlist",
                                    tint = NuvioTextPrimary
                                )
                            }

                            IconButton(
                                onClick = { onItemClick(item) },
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.14f))
                                    .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = "Details",
                                    tint = NuvioTextPrimary
                                )
                            }
                        }
                    }
                }
            }
        }

        if (heroItems.size > 1) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(top = 10.dp)
            ) {
                repeat(heroItems.size) { index ->
                    val active = pagerState.currentPage == index
                    Box(
                        modifier = Modifier
                            .height(5.dp)
                            .width(if (active) 18.dp else 5.dp)
                            .clip(CircleShape)
                            .background(
                                if (active) MaterialTheme.colorScheme.primary
                                else Color.White.copy(alpha = 0.28f)
                            )
                    )
                }
            }
        }
    }
}

@Composable
fun MediaPosterRow(
    row: CatalogRow,
    cardStyle: CardStyle = CardStyle.POSTER,
    showRatingBadges: Boolean = true,
    hideCardLabels: Boolean = false,
    watchedIds: Set<String> = emptySet(),
    onHeaderClick: (() -> Unit)? = null,
    onItemClick: (MediaItem) -> Unit,
    onItemLongClick: ((MediaItem) -> Unit)? = null
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (onHeaderClick != null) Modifier.clickable(onClick = onHeaderClick) else Modifier)
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = row.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = NuvioTextPrimary
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = row.sourceLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = NuvioTextSecondary
                )
                Icon(
                    Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = NuvioTextSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(row.items, key = { "${row.id}_${it.id}" }) { item ->
                MediaPosterCard(
                    item = item,
                    cardStyle = cardStyle,
                    showRatingBadge = showRatingBadges,
                    hideLabel = hideCardLabels,
                    isWatched = item.id in watchedIds,
                    onClick = { onItemClick(item) },
                    onLongClick = onItemLongClick?.let { cb -> { cb(item) } }
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MediaPosterCard(
    item: MediaItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    cardStyle: CardStyle = CardStyle.POSTER,
    showRatingBadge: Boolean = true,
    hideLabel: Boolean = false,
    isWatched: Boolean = false,
    onLongClick: (() -> Unit)? = null
) {
    val cardWidth = if (cardStyle == CardStyle.LANDSCAPE) 216.dp else 124.dp
    val ratio = if (cardStyle == CardStyle.LANDSCAPE) 16f / 9f else 2f / 3f
    val imageModel = if (cardStyle == CardStyle.LANDSCAPE) {
        item.backdropUrl ?: item.posterUrl
    } else {
        item.posterUrl ?: item.backdropUrl
    }

    Column(
        modifier = modifier
            .width(cardWidth)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            ),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(ratio)
                .clip(RoundedCornerShape(14.dp))
                .background(NuvioSurface)
                .border(0.75.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(14.dp))
        ) {
            ZuuvioAsyncImage(
                primaryUrl = imageModel,
                fallbackUrl = if (cardStyle == CardStyle.LANDSCAPE) item.posterUrl else item.backdropUrl,
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                fallbackTitle = item.title,
                modifier = Modifier.fillMaxSize()
            )
            if (isWatched) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.9f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Check, contentDescription = "Watched", tint = Color.White, modifier = Modifier.size(13.dp))
                }
            }
            if (showRatingBadge) {
                item.rating?.let { score ->
                    Surface(
                        color = Color.Black.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                Icons.Default.Star,
                                contentDescription = null,
                                tint = NuvioAccentGold,
                                modifier = Modifier.size(10.dp)
                            )
                            Text(
                                text = String.format(Locale.US, "%.1f", score),
                                style = MaterialTheme.typography.labelMedium,
                                fontSize = 11.sp,
                                color = NuvioTextPrimary
                            )
                        }
                    }
                }
            }
        }

        if (!hideLabel) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium,
                fontSize = 13.sp,
                color = NuvioTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ContinueWatchingRow(
    items: List<WatchProgress>,
    onResumeClick: (WatchProgress) -> Unit,
    onLongClick: ((WatchProgress) -> Unit)? = null
) {
    if (items.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Continue Watching",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = NuvioTextPrimary,
            modifier = Modifier.padding(horizontal = 20.dp)
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(items, key = { "${it.mediaId}_${it.season}_${it.episode}" }) { progress ->
                Column(
                    modifier = Modifier
                        .width(228.dp)
                        .combinedClickable(
                            onClick = { onResumeClick(progress) },
                            onLongClick = onLongClick?.let { cb -> { cb(progress) } }
                        ),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(NuvioSurface)
                            .border(0.75.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(14.dp))
                    ) {
                        ZuuvioAsyncImage(
                            primaryUrl = progress.backdropUrl ?: progress.posterUrl,
                            fallbackUrl = progress.posterUrl,
                            contentDescription = progress.title,
                            contentScale = ContentScale.Crop,
                            fallbackTitle = progress.title,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.7f))
                                    )
                                )
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.6f))
                                .border(1.dp, Color.White.copy(alpha = 0.3f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = "Resume", tint = NuvioTextPrimary)
                        }
                        LinearProgressIndicator(
                            progress = { progress.progressFraction },
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = Color.White.copy(alpha = 0.25f),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(3.dp)
                        )
                    }
                    Text(
                        text = progress.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontSize = 13.sp,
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
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun TagBadge(text: String) {
    Surface(
        color = NuvioSurfaceElevated.copy(alpha = 0.85f),
        shape = CircleShape
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = NuvioTextPrimary,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun RatingBadge(rating: Double) {
    Surface(
        color = Color.Black.copy(alpha = 0.72f),
        shape = CircleShape
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(Icons.Default.Star, contentDescription = null, tint = NuvioAccentGold, modifier = Modifier.size(13.dp))
            Text(
                text = String.format(Locale.US, "%.1f", rating),
                style = MaterialTheme.typography.labelMedium,
                color = NuvioTextPrimary
            )
        }
    }
}

@Composable
fun ProfileAvatarChip(
    profile: UserProfile,
    onClick: () -> Unit
) {
    Surface(
        color = Color(profile.accentColorHex).copy(alpha = 0.24f),
        shape = CircleShape,
        modifier = Modifier
            .height(34.dp)
            .widthIn(min = 34.dp, max = 112.dp)
            .clip(CircleShape)
            .border(1.dp, Color(profile.accentColorHex).copy(alpha = 0.85f), CircleShape)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(text = profile.avatarEmoji, fontSize = 14.sp)
            Text(
                text = profile.name,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = NuvioTextPrimary,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
