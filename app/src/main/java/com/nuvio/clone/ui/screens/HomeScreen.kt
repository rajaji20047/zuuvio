package com.nuvio.clone.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nuvio.clone.model.AppSettings
import com.nuvio.clone.model.CatalogRow
import com.nuvio.clone.model.MediaItem
import com.nuvio.clone.model.ProfileLibraryState
import com.nuvio.clone.model.UserProfile
import com.nuvio.clone.model.WatchProgress
import com.nuvio.clone.ui.components.ContinueWatchingRow
import com.nuvio.clone.ui.components.HeroSpotlightBanner
import com.nuvio.clone.ui.components.MediaPosterRow
import com.nuvio.clone.ui.components.ProfileAvatarChip
import com.nuvio.clone.ui.theme.NuvioBg
import com.nuvio.clone.ui.theme.NuvioTextPrimary

@Composable
fun HomeScreen(
    activeProfile: UserProfile,
    settings: AppSettings,
    rows: List<CatalogRow>,
    library: ProfileLibraryState,
    isLoading: Boolean,
    onRefresh: () -> Unit,
    onItemClick: (MediaItem) -> Unit,
    onToggleWatchlist: (MediaItem) -> Unit,
    onResumeProgress: (WatchProgress) -> Unit,
    onSwitchProfileClick: () -> Unit
) {
    val heroItem = rows.firstOrNull()?.items?.firstOrNull()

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
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(22.dp)
            ) {
                if (settings.showHeroBanner && heroItem != null) {
                    item(key = "hero") {
                        val saved = library.watchlist.any { it.id == heroItem.id }
                        HeroSpotlightBanner(
                            item = heroItem,
                            isInWatchlist = saved,
                            onPlayClick = { onItemClick(heroItem) },
                            onWatchlistClick = { onToggleWatchlist(heroItem) }
                        )
                    }
                } else {
                    item(key = "top_spacer") { Spacer(Modifier.height(72.dp)) }
                }

                if (library.continueWatching.isNotEmpty()) {
                    item(key = "continue_watching") {
                        ContinueWatchingRow(
                            items = library.continueWatching,
                            onResumeClick = onResumeProgress
                        )
                    }
                }

                items(rows, key = { it.id }) { row ->
                    MediaPosterRow(
                        row = row,
                        cardStyle = settings.cardStyle,
                        showRatingBadges = settings.showRatingBadges,
                        onItemClick = onItemClick
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "NUVIO",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(onClick = onRefresh) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = NuvioTextPrimary)
                }
                ProfileAvatarChip(profile = activeProfile, onClick = onSwitchProfileClick)
            }
        }
    }
}
