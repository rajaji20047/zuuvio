package com.zuuvio.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zuuvio.app.data.reikai.DiscoveryFeeds
import com.zuuvio.app.model.AppSettings
import com.zuuvio.app.model.CardStyle
import com.zuuvio.app.model.CatalogRow
import com.zuuvio.app.model.HeroStyle
import com.zuuvio.app.model.MediaItem
import com.zuuvio.app.model.ProfileLibraryState
import com.zuuvio.app.model.WatchProgress
import com.zuuvio.app.ui.components.ContinueWatchingRow
import com.zuuvio.app.ui.components.HeroSpotlightCarousel
import com.zuuvio.app.ui.components.MediaPosterRow
import com.zuuvio.app.ui.components.ReikaiProgressiveEdge
import com.zuuvio.app.ui.components.ReikaiSectionHeader
import com.zuuvio.app.ui.components.ReikaiTopBar
import com.zuuvio.app.ui.components.nuvioTopSafePadding
import com.zuuvio.app.ui.components.rememberNuvioSafeBottomPadding
import com.zuuvio.app.ui.theme.NuvioBorder
import com.zuuvio.app.ui.theme.NuvioSurface
import com.zuuvio.app.ui.theme.NuvioTextPrimary
import com.zuuvio.app.ui.theme.NuvioTextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    settings: AppSettings,
    heroItems: List<MediaItem>,
    rows: List<CatalogRow>,
    library: ProfileLibraryState,
    isLoading: Boolean,
    onItemClick: (MediaItem) -> Unit,
    onItemLongClick: (MediaItem) -> Unit,
    onOpenCatalogRow: (CatalogRow) -> Unit,
    onResumeProgress: (WatchProgress) -> Unit,
    onProgressLongClick: (WatchProgress) -> Unit,
    onRefreshHome: () -> Unit = {},
    onHeroPlay: ((MediaItem) -> Unit)? = null,
    onHeroWatchlist: ((MediaItem) -> Unit)? = null,
    onOpenSearch: (() -> Unit)? = null,
    onOpenDownloads: (() -> Unit)? = null,
    onOpenLanguageFeed: ((DiscoveryFeeds.LangFeed) -> Unit)? = null,
    onOpenGenreFeed: ((DiscoveryFeeds.GenreFeed) -> Unit)? = null
) {
    val listState = rememberLazyListState()
    val accent = MaterialTheme.colorScheme.primary
    val watchedIds = library.watchedIds
    val watchlistIds = library.watchlist.map { it.id }.toSet()

    PullToRefreshBox(
        isRefreshing = isLoading && (rows.isNotEmpty() || heroItems.isNotEmpty()),
        onRefresh = onRefreshHome,
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        if (isLoading && rows.isEmpty() && heroItems.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = accent)
            }
        } else if (!isLoading && rows.isEmpty() && heroItems.isEmpty() && library.continueWatching.isEmpty()) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "No catalogs loaded yet",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = NuvioTextPrimary
                )
                Text(
                    text = "Check your connection or active addons/catalogs in Settings.",
                    style = MaterialTheme.typography.bodySmall,
                    color = NuvioTextSecondary
                )
                Button(onClick = onRefreshHome) {
                    Text("Reload Catalogs", fontWeight = FontWeight.Bold)
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = rememberNuvioSafeBottomPadding(108.dp)),
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                if (settings.showHeroBanner && heroItems.isNotEmpty()) {
                    item(key = "hero") {
                        HeroSpotlightCarousel(
                            items = heroItems,
                            onPlay = onHeroPlay ?: onItemClick,
                            onInfo = onItemClick,
                            onWatchlist = { item -> onHeroWatchlist?.invoke(item) },
                            isSaved = { it.id in watchlistIds },
                            showNewSoonTags = settings.showNewSoonTags,
                            showHeroOverview = settings.showHeroOverview,
                            showRatingBadges = settings.showRatingBadges,
                            preferBackdrop = settings.heroArtworkBackdrop,
                            compactMetadata = settings.heroCompactMetadata,
                            showDetailsButton = settings.showHeroDetailsButton,
                            heroHeight = if (settings.heroStyle == HeroStyle.CARD) 420.dp else 490.dp
                        )
                    }
                } else {
                    item(key = "top_spacer") {
                        Spacer(
                            Modifier
                                .nuvioTopSafePadding()
                                .height(72.dp)
                        )
                    }
                }

                if (settings.showContinueWatching && library.continueWatching.isNotEmpty()) {
                    item(key = "continue_watching") {
                        ContinueWatchingRow(
                            items = library.continueWatching,
                            showReadyBadge = settings.showCwReadyBadge,
                            showAccentBar = settings.showCatalogAccent,
                            onResume = onResumeProgress,
                            onRemove = onProgressLongClick
                        )
                    }
                }

                // Enhanced Smart Shelf (only when enabled & Quiet Home Mode is off)
                if (settings.smartShelvesEnabled && !settings.quietHomeMode && library.watchlist.isNotEmpty()) {
                    val smartItems = (library.watchlist.reversed() + rows.flatMap { it.items })
                        .distinctBy { it.id }
                        .take(12)
                    if (smartItems.isNotEmpty()) {
                        item(key = "smart_shelf") {
                            MediaPosterRow(
                                title = "Picked For You",
                                subtitle = null,
                                items = smartItems,
                                watchedIds = watchedIds,
                                showTitleUnderPoster = !settings.hideCardLabels,
                                showNewSoonTags = settings.showNewSoonTags,
                                showRatingBadges = settings.showRatingBadges,
                                showCatalogAccent = settings.showCatalogAccent,
                                posterWidthDp = settings.posterWidthDp,
                                posterCornerRadiusDp = settings.posterCornerRadiusDp,
                                isLandscape = settings.cardStyle == CardStyle.LANDSCAPE,
                                onItemClick = onItemClick,
                                onItemLongClick = onItemLongClick,
                                onSeeAll = null
                            )
                        }
                    }
                }

                // Managed Catalog Rows (movies, series, live, custom catalogs)
                items(
                    items = rows,
                    key = { "${it.id}_${it.sourceLabel}" }
                ) { row ->
                    MediaPosterRow(
                        title = row.title,
                        subtitle = "See all",
                        items = row.items,
                        watchedIds = watchedIds,
                        showTitleUnderPoster = !settings.hideCardLabels,
                        showNewSoonTags = settings.showNewSoonTags,
                        showRatingBadges = settings.showRatingBadges,
                        showCatalogAccent = settings.showCatalogAccent,
                        posterWidthDp = settings.posterWidthDp,
                        posterCornerRadiusDp = settings.posterCornerRadiusDp,
                        isLandscape = settings.cardStyle == CardStyle.LANDSCAPE,
                        onItemClick = onItemClick,
                        onItemLongClick = onItemLongClick,
                        onSeeAll = { onOpenCatalogRow(row) }
                    )
                }
            }
        }

        // Top Scrim + ReikaiTopBar (clean brand + title without Search or Downloads buttons)
        ReikaiProgressiveEdge(
            top = true,
            heightDp = 104,
            modifier = Modifier.align(Alignment.TopCenter)
        )
        ReikaiTopBar(
            title = "Zuuvio",
            onOpenSearch = null,
            onOpenDownloads = null,
            modifier = Modifier.align(Alignment.TopCenter)
        )
    }
}
