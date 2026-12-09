package com.nuvio.clone.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.nuvio.clone.model.CardStyle
import com.nuvio.clone.model.CatalogRow
import com.nuvio.clone.model.MediaItem
import com.nuvio.clone.model.UserProfile
import com.nuvio.clone.model.WatchProgress
import com.nuvio.clone.ui.theme.NuvioAccentGold
import com.nuvio.clone.ui.theme.NuvioBg
import com.nuvio.clone.ui.theme.NuvioBorder
import com.nuvio.clone.ui.theme.NuvioSurface
import com.nuvio.clone.ui.theme.NuvioSurfaceElevated
import com.nuvio.clone.ui.theme.NuvioTextPrimary
import com.nuvio.clone.ui.theme.NuvioTextSecondary
import java.util.Locale

@Composable
fun HeroSpotlightBanner(
    item: MediaItem,
    isInWatchlist: Boolean,
    onPlayClick: () -> Unit,
    onWatchlistClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(430.dp)
            .clickable(onClick = onPlayClick)
    ) {
        AsyncImage(
            model = item.backdropUrl ?: item.posterUrl,
            contentDescription = item.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.25f),
                            Color.Transparent,
                            NuvioBg.copy(alpha = 0.82f),
                            NuvioBg
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TagBadge(text = item.type.label.uppercase())
                item.year?.let { TagBadge(text = it) }
                item.rating?.let { RatingBadge(rating = it) }
            }

            Text(
                text = item.title,
                style = MaterialTheme.typography.headlineLarge,
                color = NuvioTextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (item.overview.isNotBlank()) {
                Text(
                    text = item.overview,
                    style = MaterialTheme.typography.bodyMedium,
                    color = NuvioTextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(top = 4.dp)
            ) {
                Button(
                    onClick = onPlayClick,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Watch Now", fontWeight = FontWeight.SemiBold)
                }

                OutlinedButton(
                    onClick = onWatchlistClick,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = NuvioTextPrimary)
                ) {
                    Icon(
                        imageVector = if (isInWatchlist) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                        contentDescription = "Watchlist"
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (isInWatchlist) "Saved" else "Watchlist")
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
    onItemClick: (MediaItem) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = row.title,
                style = MaterialTheme.typography.titleLarge,
                color = NuvioTextPrimary
            )
            Surface(
                color = NuvioSurfaceElevated,
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = row.sourceLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = NuvioTextSecondary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(row.items, key = { "${row.id}_${it.id}" }) { item ->
                MediaPosterCard(
                    item = item,
                    cardStyle = cardStyle,
                    showRatingBadge = showRatingBadges,
                    onClick = { onItemClick(item) }
                )
            }
        }
    }
}

@Composable
fun MediaPosterCard(
    item: MediaItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    cardStyle: CardStyle = CardStyle.POSTER,
    showRatingBadge: Boolean = true
) {
    val cardWidth = if (cardStyle == CardStyle.LANDSCAPE) 210.dp else 126.dp
    val ratio = if (cardStyle == CardStyle.LANDSCAPE) 16f / 9f else 2f / 3f
    val imageModel = if (cardStyle == CardStyle.LANDSCAPE) {
        item.backdropUrl ?: item.posterUrl
    } else {
        item.posterUrl ?: item.backdropUrl
    }

    Column(
        modifier = modifier
            .width(cardWidth)
            .clickable(onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(ratio)
                .clip(RoundedCornerShape(12.dp))
                .background(NuvioSurface)
                .border(1.dp, NuvioBorder, RoundedCornerShape(12.dp))
        ) {
            AsyncImage(
                model = imageModel,
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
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
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                Icons.Default.Star,
                                contentDescription = null,
                                tint = NuvioAccentGold,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = String.format(Locale.US, "%.1f", score),
                                style = MaterialTheme.typography.labelMedium,
                                color = NuvioTextPrimary
                            )
                        }
                    }
                }
            }
        }

        Text(
            text = item.title,
            style = MaterialTheme.typography.titleMedium,
            color = NuvioTextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        item.year?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.labelMedium,
                color = NuvioTextSecondary
            )
        }
    }
}

@Composable
fun ContinueWatchingRow(
    items: List<WatchProgress>,
    onResumeClick: (WatchProgress) -> Unit
) {
    if (items.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Continue Watching",
            style = MaterialTheme.typography.titleLarge,
            color = NuvioTextPrimary,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(items, key = { "${it.mediaId}_${it.season}_${it.episode}" }) { progress ->
                Column(
                    modifier = Modifier
                        .width(220.dp)
                        .clickable { onResumeClick(progress) },
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(NuvioSurface)
                            .border(1.dp, NuvioBorder, RoundedCornerShape(12.dp))
                    ) {
                        AsyncImage(
                            model = progress.backdropUrl ?: progress.posterUrl,
                            contentDescription = progress.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.65f)),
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
                                .height(4.dp)
                        )
                    }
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
        shape = RoundedCornerShape(6.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = NuvioTextPrimary,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun RatingBadge(rating: Double) {
    Surface(
        color = Color.Black.copy(alpha = 0.72f),
        shape = RoundedCornerShape(6.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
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
        color = Color(profile.accentColorHex).copy(alpha = 0.22f),
        shape = CircleShape,
        modifier = Modifier
            .clip(CircleShape)
            .border(1.dp, Color(profile.accentColorHex), CircleShape)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(text = profile.avatarEmoji)
            Text(
                text = profile.name,
                style = MaterialTheme.typography.labelMedium,
                color = NuvioTextPrimary
            )
        }
    }
}
