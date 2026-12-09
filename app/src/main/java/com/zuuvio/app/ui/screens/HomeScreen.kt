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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zuuvio.app.model.AppSettings
import com.zuuvio.app.model.CatalogRow
import com.zuuvio.app.model.MediaItem
import com.zuuvio.app.model.ProfileLibraryState
import com.zuuvio.app.model.UserProfile
import com.zuuvio.app.model.WatchProgress
import com.zuuvio.app.ui.components.ContinueWatchingRow
import com.zuuvio.app.ui.components.HeroSpotlightCarousel
import com.zuuvio.app.ui.components.MediaPosterRow
import com.zuuvio.app.ui.components.ProfileAvatarChip
import com.zuuvio.app.ui.components.rememberNuvioSafeBottomPadding
import com.zuuvio.app.ui.theme.NuvioBg
import com.zuuvio.app.ui.theme.NuvioTextPrimary
import com.zuuvio.app.ui.theme.NuvioTextSecondary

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
    onSwitchProfileClick: () -> Unit,
    onOpenAddons: () -> Unit
) {
    var selectedSource by remember { mutableStateOf("All Sources") }
    var sourceMenuExpanded by remember { mutableStateOf(false) }

    val availableSources = remember(rows) {
        listOf("All Sources") + rows.map { it.sourceLabel }.distinct()
    }
    val visibleRows = remember(rows, selectedSource) {
        if (selectedSource == "All Sources" || selectedSource !in availableSources) rows
        else rows.filter { it.sourceLabel == selectedSource }
    }
    val heroItems = remember(visibleRows) {
        visibleRows.firstOrNull()?.items.orEmpty()
    }
    val watchlistIds = remember(library.watchlist) {
        library.watchlist.map { it.id }.toSet()
    }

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
                            watchlistIds = watchlistIds,
                            showRatings = settings.showRatingBadges,
                            heroStyle = settings.heroStyle,
                            showOverview = settings.showHeroOverview,
                            onItemClick = onItemClick,
                            onToggleWatchlist = onToggleWatchlist
                        )
                    }
                } else {
                    item(key = "top_spacer") {
                        Spacer(
                            Modifier
                                .statusBarsPadding()
                                .height(64.dp)
                        )
                    }
                }

                if (library.continueWatching.isNotEmpty()) {
                    item(key = "continue_watching") {
                        ContinueWatchingRow(
                            items = library.continueWatching,
                            onResumeClick = onResumeProgress
                        )
                    }
                }

                items(visibleRows, key = { it.id }) { row ->
                    MediaPosterRow(
                        row = row,
                        cardStyle = settings.cardStyle,
                        showRatingBadges = settings.showRatingBadges,
                        hideCardLabels = settings.hideCardLabels,
                        onItemClick = onItemClick
                    )
                }
            }
        }

        // Translucent Nuvio-style top overlay bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent)
                    )
                )
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "ZUUVIO",
                    fontSize = 21.sp,
                    letterSpacing = 1.5.sp,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.primary
                )

                Box {
                    Surface(
                        color = Color.White.copy(alpha = 0.1f),
                        shape = CircleShape,
                        modifier = Modifier
                            .clip(CircleShape)
                            .border(0.75.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                            .clickable { sourceMenuExpanded = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = selectedSource,
                                style = MaterialTheme.typography.labelMedium,
                                color = NuvioTextPrimary
                            )
                            Icon(
                                Icons.Default.KeyboardArrowDown,
                                contentDescription = "Filter Source",
                                tint = NuvioTextSecondary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = sourceMenuExpanded,
                        onDismissRequest = { sourceMenuExpanded = false }
                    ) {
                        availableSources.forEach { source ->
                            DropdownMenuItem(
                                text = { Text(source) },
                                onClick = {
                                    selectedSource = source
                                    sourceMenuExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(onClick = onOpenAddons, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Default.Extension, contentDescription = "Addons", tint = NuvioTextPrimary, modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = onRefresh, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = NuvioTextPrimary, modifier = Modifier.size(20.dp))
                }
                ProfileAvatarChip(profile = activeProfile, onClick = onSwitchProfileClick)
            }
        }
    }
}
