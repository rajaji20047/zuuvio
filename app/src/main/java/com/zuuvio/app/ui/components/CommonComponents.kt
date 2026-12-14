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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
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
import com.zuuvio.app.model.WatchProgress
import com.zuuvio.app.ui.theme.NuvioAccentGold
import com.zuuvio.app.ui.theme.NuvioBg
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
    showRatings: Boolean,
    heroStyle: HeroStyle = HeroStyle.FULL_BLEED,
    showOverview: Boolean = true,
    onItemClick: (MediaItem) -> Unit,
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
                    if (isCardStyle) Modifier.padding(top = statusTop + 12.dp, start = 20.dp, end = 20.dp)
                    else Modifier
                )
                .height(if (isCardStyle) 460.dp else 540.dp)
                .clip(
                    if (isCardStyle) RoundedCornerShape(24.dp)
                    else RoundedCornerShape(0.dp)
                )
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                val item = heroItems[page]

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
                                    0.22f to Color.Transparent,
                                    0.58f to Color.Black.copy(alpha = 0.45f),
                                    0.82f to NuvioBg.copy(alpha = 0.88f),
                                    1.0f to NuvioBg
                                )
                            )
                    )

                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 14.dp),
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

                        // Nuvio-style Rating + Meta line
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (showRatings && item.rating != null) {
                                Surface(
                                    color = NuvioAccentGold.copy(alpha = 0.18f),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = "IMDb ${String.format(Locale.US, "%.1f", item.rating)}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = NuvioAccentGold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            val metaParts = buildList {
                                add(item.type.label)
                                if (item.genres.isNotEmpty()) add(item.genres.take(2).joinToString(" • "))
                                item.year?.let { add(it) }
                            }
                            Text(
                                text = metaParts.joinToString(" • "),
                                style = MaterialTheme.typography.labelMedium,
                                color = NuvioTextPrimary.copy(alpha = 0.88f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Compact Nuvio status pill
                        Surface(
                            color = Color.White.copy(alpha = 0.08f),
                            shape = CircleShape,
                            modifier = Modifier.border(0.75.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                        ) {
                            Text(
                                text = "${item.type.label.uppercase()}  |  RELEASED",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.6.sp,
                                color = NuvioTextPrimary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }

                        if (showOverview && item.overview.isNotBlank()) {
                            Text(
                                text = item.overview,
                                style = MaterialTheme.typography.bodyMedium,
                                fontSize = 13.sp,
                                color = NuvioTextSecondary,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Sleek Nuvio "Details" glass pill button
                        Surface(
                            color = Color.White.copy(alpha = 0.14f),
                            shape = CircleShape,
                            modifier = Modifier
                                .padding(top = 4.dp)
                                .clip(CircleShape)
                                .border(0.85.dp, Color.White.copy(alpha = 0.24f), CircleShape)
                                .clickable { onItemClick(item) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 22.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = "Details",
                                    tint = NuvioTextPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Details",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                    color = NuvioTextPrimary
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
                modifier = Modifier.padding(top = 8.dp)
            ) {
                repeat(heroItems.size) { index ->
                    val active = pagerState.currentPage == index
                    Box(
                        modifier = Modifier
                            .height(6.dp)
                            .width(if (active) 20.dp else 6.dp)
                            .clip(CircleShape)
                            .background(
                                if (active) Color.White
                                else Color.White.copy(alpha = 0.3f)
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
            Text(
                text = row.title,
                style = MaterialTheme.typography.titleLarge,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = NuvioTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.ChevronRight,
                    contentDescription = "See all",
                    tint = NuvioTextPrimary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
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
    val cardWidth = if (cardStyle == CardStyle.LANDSCAPE) 210.dp else 110.dp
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
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(ratio)
                .clip(RoundedCornerShape(12.dp))
                .background(NuvioSurface)
                .border(0.75.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(12.dp))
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
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.92f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Check, contentDescription = "Watched", tint = Color.White, modifier = Modifier.size(12.dp))
                }
            }
        }

        if (!hideLabel) {
            Text(
                text = item.title,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = NuvioTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val genreText = item.genres.firstOrNull() ?: item.type.label
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = genreText,
                    fontSize = 11.sp,
                    color = NuvioTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (showRatingBadge && item.rating != null) {
                    Text("•", fontSize = 11.sp, color = NuvioTextSecondary)
                    Icon(Icons.Default.Star, contentDescription = null, tint = NuvioAccentGold, modifier = Modifier.size(11.dp))
                    Text(
                        text = String.format(Locale.US, "%.1f", item.rating),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = NuvioTextSecondary
                    )
                }
            }
            item.year?.let { y ->
                Text(
                    text = y,
                    fontSize = 11.sp,
                    color = NuvioTextSecondary.copy(alpha = 0.8f),
                    maxLines = 1
                )
            }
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
            fontSize = 18.sp,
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
                        .width(210.dp)
                        .combinedClickable(
                            onClick = { onResumeClick(progress) },
                            onLongClick = onLongClick?.let { cb -> { cb(progress) } }
                        ),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(NuvioSurface)
                            .border(0.75.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(12.dp))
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
                                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f))
                                    )
                                )
                        )
                        if (progress.season != null && progress.episode != null) {
                            Text(
                                text = "S${progress.season} E${progress.episode}",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(horizontal = 8.dp, vertical = 7.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.55f))
                                .border(0.75.dp, Color.White.copy(alpha = 0.3f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = "Resume", tint = Color.White, modifier = Modifier.size(18.dp))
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
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = NuvioTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val sub = if (progress.season != null && progress.episode != null) {
                        "Episode ${progress.episode}"
                    } else {
                        "${(progress.progressFraction * 100).toInt()}% watched"
                    }
                    Text(
                        text = sub,
                        fontSize = 11.sp,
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
        color = Color.White.copy(alpha = 0.08f),
        shape = CircleShape,
        modifier = Modifier.border(0.75.dp, Color.White.copy(alpha = 0.14f), CircleShape)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = NuvioTextPrimary,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}
