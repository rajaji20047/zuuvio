package com.zuuvio.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.zuuvio.app.model.AppSettings
import com.zuuvio.app.model.CatalogRow
import com.zuuvio.app.model.MediaItem
import com.zuuvio.app.model.ProfileLibraryState
import com.zuuvio.app.model.WatchProgress
import com.zuuvio.app.ui.components.ContinueWatchingRow
import com.zuuvio.app.ui.components.HeroSpotlightCarousel
import com.zuuvio.app.ui.components.MediaPosterRow
import com.zuuvio.app.ui.components.nuvioTopSafePadding
import com.zuuvio.app.ui.components.rememberNuvioSafeBottomPadding
import com.zuuvio.app.ui.theme.NuvioBg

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
    onProgressLongClick: (WatchProgress) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NuvioBg)
    ) {
        if (isLoading && rows.isEmpty()) {
            CircularProgressIndicator(
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.align(Alignment.Center)
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = rememberNuvioSafeBottomPadding(96.dp)),
                verticalArrangement = Arrangement.spacedBy(22.dp)
            ) {
                if (settings.showHeroBanner && heroItems.isNotEmpty()) {
                    item(key = "hero") {
                        HeroSpotlightCarousel(
                            items = heroItems,
                            showRatings = settings.showRatingBadges,
                            heroStyle = settings.heroStyle,
                            showOverview = settings.showHeroOverview,
                            onItemClick = onItemClick
                        )
                    }
                } else {
                    item(key = "top_spacer") {
                        Spacer(Modifier.nuvioTopSafePadding().height(8.dp))
                    }
                }

                if (library.continueWatching.isNotEmpty()) {
                    item(key = "continue_watching") {
                        ContinueWatchingRow(
                            items = library.continueWatching,
                            onResumeClick = onResumeProgress,
                            onLongClick = onProgressLongClick
                        )
                    }
                }

                items(rows, key = { it.id }) { row ->
                    MediaPosterRow(
                        row = row,
                        cardStyle = settings.cardStyle,
                        showRatingBadges = settings.showRatingBadges,
                        hideCardLabels = settings.hideCardLabels,
                        watchedIds = library.watchedIds,
                        onHeaderClick = { onOpenCatalogRow(row) },
                        onItemClick = onItemClick,
                        onItemLongClick = onItemLongClick
                    )
                }
            }
        }
    }
}
