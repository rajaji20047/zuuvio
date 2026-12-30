package com.zuuvio.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zuuvio.app.data.reikai.ExternalPlayer
import com.zuuvio.app.data.reikai.Haptic
import com.zuuvio.app.data.reikai.StreamBadges
import com.zuuvio.app.data.reikai.StreamRank
import com.zuuvio.app.data.reikai.ZuuvioHaptics
import com.zuuvio.app.model.MediaItem
import com.zuuvio.app.model.StreamSource
import com.zuuvio.app.model.WatchProgress
import com.zuuvio.app.ui.components.MediaTitleLogoOrText
import com.zuuvio.app.ui.components.ZuuvioAsyncImage
import com.zuuvio.app.ui.components.nuvioTopSafePadding
import com.zuuvio.app.ui.components.rememberNuvioSafeBottomPadding
import com.zuuvio.app.ui.theme.NuvioAccentGold
import com.zuuvio.app.ui.theme.NuvioSurface
import com.zuuvio.app.ui.theme.NuvioSurfaceElevated
import com.zuuvio.app.ui.theme.NuvioTextPrimary
import com.zuuvio.app.ui.theme.NuvioTextSecondary
import com.zuuvio.app.ui.viewmodel.DetailUiState

private enum class StreamSortMode(val label: String, val headerTag: String) {
    BEST_MATCH("Best match", "BEST MATCH FIRST"),
    HIGHEST_QUALITY("Highest quality", "HIGHEST QUALITY FIRST"),
    SMALLEST_SIZE("Smallest size", "SMALLEST SIZE FIRST"),
    MOST_SEEDERS("Most seeders", "MOST SEEDERS FIRST")
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun StreamsScreen(
    state: DetailUiState,
    continueWatching: List<WatchProgress>,
    lastUsedStreamUrl: String?,
    lastUsedStreamAddon: String?,
    useExternalPlayer: Boolean,
    pinnedAddons: Set<String> = emptySet(),
    onTogglePinAddon: (String) -> Unit = {},
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onPlayStream: (StreamSource, Long) -> Unit,
    onDownloadStream: (StreamSource, MediaItem, Int?, Int?, String?) -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val detail = state.detail
    val item = detail?.item
    val accent = MaterialTheme.colorScheme.primary
    val bgColor = MaterialTheme.colorScheme.background

    var selectedAddon by remember(state.streams) { mutableStateOf<String?>(null) }
    var sortMode by remember { mutableStateOf(StreamSortMode.BEST_MATCH) }
    var sortMenuExpanded by remember { mutableStateOf(false) }

    // Stream Rules state
    var showRulesSheet by remember { mutableStateOf(false) }
    var showDirectUrlDialog by remember { mutableStateOf(false) }
    var directUrlInput by remember { mutableStateOf("") }

    var ruleResolution by remember { mutableStateOf<String?>(null) } // null = All, "4K", "1080p", "720p"
    var ruleCodec by remember { mutableStateOf<String?>(null) }      // null = All, "H.264", "HEVC", "AV1"
    var ruleLanguage by remember { mutableStateOf<String?>(null) }   // null = All, "HI", "EN", "Multi"
    var ruleHideCam by remember { mutableStateOf(true) }
    var ruleInstantOnly by remember { mutableStateOf(false) }

    val addonNames = remember(state.streams, pinnedAddons) {
        state.streams.map { it.addonName.ifBlank { "Source" } }
            .distinct()
            .sortedByDescending { name -> pinnedAddons.any { it.equals(name, ignoreCase = true) } }
    }
    val bestDeviceStream = remember(state.streams) { state.streams.firstOrNull() }

    val filteredStreams = remember(
        state.streams,
        selectedAddon,
        sortMode,
        ruleResolution,
        ruleCodec,
        ruleLanguage,
        ruleHideCam,
        ruleInstantOnly,
        pinnedAddons
    ) {
        val base = state.streams.filter { stream ->
            val b = StreamRank.badges(stream)
            val addonOk = selectedAddon == null || stream.addonName.ifBlank { "Source" }.equals(selectedAddon, ignoreCase = true)
            val camOk = !ruleHideCam || !b.isCam
            val instantOk = !ruleInstantOnly || (!(stream.isTorrent || stream.url.startsWith("magnet:", true)) || b.isCached)
            val resOk = ruleResolution == null || b.qualityLabel.equals(ruleResolution, ignoreCase = true)
            val codecOk = ruleCodec == null || b.primaryCodec.equals(ruleCodec, ignoreCase = true)
            val langOk = ruleLanguage == null || b.langTags.any { it.equals(ruleLanguage, ignoreCase = true) }
            addonOk && camOk && instantOk && resOk && codecOk && langOk
        }
        val sorted = when (sortMode) {
            StreamSortMode.BEST_MATCH -> base
            StreamSortMode.HIGHEST_QUALITY -> base.sortedWith(
                compareByDescending<StreamSource> { it.resolvedQualityInt }
                    .thenByDescending { StreamRank.badges(it).isCached }
            )
            StreamSortMode.SMALLEST_SIZE -> base.sortedWith(
                compareBy<StreamSource> {
                    val sz = StreamRank.sizeGb(it)
                    if (sz > 0.0) sz else 999.0
                }.thenByDescending { it.resolvedQualityInt }
            )
            StreamSortMode.MOST_SEEDERS -> base.sortedByDescending { StreamRank.seeders(it) }
        }
        if (pinnedAddons.isEmpty()) sorted
        else sorted.sortedByDescending { stream ->
            val addon = stream.addonName.ifBlank { "Source" }
            pinnedAddons.any { it.equals(addon, ignoreCase = true) }
        }
    }

    val activeRulesCount = listOfNotNull(
        ruleResolution,
        ruleCodec,
        ruleLanguage,
        if (ruleInstantOnly) "instant" else null,
        if (!ruleHideCam) "cam" else null
    ).size

    val matchedEpisodeStill = remember(detail, state.streamTargetSeason, state.streamTargetEpisode) {
        val s = state.streamTargetSeason
        val e = state.streamTargetEpisode
        if (s != null && e != null) {
            detail?.episodesBySeason?.get(s)?.firstOrNull { it.number == e }?.thumbnailUrl
        } else null
    }
    val headerArtUrl = matchedEpisodeStill ?: item?.backdropUrl ?: item?.posterUrl

    val resumeProgress = remember(continueWatching, item?.id, state.streamTargetSeason, state.streamTargetEpisode) {
        if (item == null) null
        else continueWatching.firstOrNull { wp ->
            wp.mediaId == item.id &&
                wp.season == state.streamTargetSeason &&
                wp.episode == state.streamTargetEpisode &&
                wp.positionMs > 5_000L
        }
    }

    fun launchStream(stream: StreamSource, positionMs: Long = 0L) {
        if (useExternalPlayer) {
            val played = ExternalPlayer.open(
                c = context,
                url = stream.url,
                title = item?.title ?: stream.title,
                headers = stream.headers,
                subtitles = stream.subtitles,
                positionMs = positionMs
            )
            if (!played) onPlayStream(stream, positionMs)
        } else {
            onPlayStream(stream, positionMs)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = rememberNuvioSafeBottomPadding(32.dp)),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Top Episode / Movie Backdrop Hero Header
            item(key = "stream_hero") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(225.dp)
                ) {
                    ZuuvioAsyncImage(
                        primaryUrl = headerArtUrl,
                        fallbackUrl = item?.posterUrl,
                        contentDescription = state.streamTargetLabel,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0.0f to Color.Black.copy(alpha = 0.55f),
                                    0.35f to bgColor.copy(alpha = 0.25f),
                                    0.72f to bgColor.copy(alpha = 0.78f),
                                    1.0f to bgColor
                                )
                            )
                    )

                    // Top-left Back Circle
                    Box(
                        modifier = Modifier
                            .nuvioTopSafePadding()
                            .padding(start = 16.dp, top = 10.dp)
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.45f))
                            .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                            .clickable {
                                ZuuvioHaptics.perform(view, Haptic.CLICK)
                                onBack()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // Bottom-left Title Stack
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        val kicker = if (state.streamTargetSeason != null && state.streamTargetEpisode != null) {
                            "S${state.streamTargetSeason} E${state.streamTargetEpisode}"
                        } else {
                            item?.type?.name ?: "MOVIE"
                        }
                        Text(
                            text = kicker,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = accent
                        )
                        if (state.streamTargetSeason == null && !item?.logoUrl.isNullOrBlank()) {
                            MediaTitleLogoOrText(
                                title = item?.title ?: state.streamTargetLabel,
                                logoUrl = item?.logoUrl,
                                maxLogoHeight = 62.dp,
                                maxLogoWidth = 230.dp
                            ) {
                                Text(
                                    text = item?.title ?: state.streamTargetLabel,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    lineHeight = 27.sp,
                                    color = Color.White,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        } else {
                            Text(
                                text = state.streamTargetEpisodeTitle?.takeIf { it.isNotBlank() }
                                    ?: item?.title
                                    ?: state.streamTargetLabel,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold,
                                lineHeight = 27.sp,
                                color = Color.White,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (state.streamTargetSeason != null && item != null) {
                            Text(
                                text = item.title,
                                fontSize = 13.sp,
                                color = NuvioTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else if (item?.year != null) {
                            Text(
                                text = listOfNotNull(item.year, item.genres.take(2).joinToString(", ").takeIf { it.isNotBlank() }).joinToString(" • "),
                                fontSize = 13.sp,
                                color = NuvioTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // 2. Resume Capsule (when saved WatchProgress exists)
            if (resumeProgress != null && bestDeviceStream != null) {
                item(key = "resume_pill") {
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                            modifier = Modifier.clickable {
                                ZuuvioHaptics.perform(view, Haptic.CLICK)
                                launchStream(bestDeviceStream, resumeProgress.positionMs)
                            }
                        ) {
                            Text(
                                text = "Resume from ${formatResumeClock(resumeProgress.positionMs)}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp)
                            )
                        }
                    }
                }
            }

            // 3. Refresh Circle + Horizontal Addon Filter Pills Row
            item(key = "addon_filter_row") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item(key = "refresh_btn") {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF18181D))
                                .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                                .clickable(enabled = !state.isLoadingStreams) {
                                    ZuuvioHaptics.perform(view, Haptic.CLICK)
                                    onRefresh()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (state.isLoadingStreams) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = accent
                                )
                            } else {
                                Icon(
                                    Icons.Default.Refresh,
                                    contentDescription = "Refresh Streams",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    item(key = "addon_all") {
                        AddonPillChip(
                            label = "All",
                            selected = selectedAddon == null,
                            accent = accent,
                            onClick = {
                                ZuuvioHaptics.perform(view, Haptic.CLICK)
                                selectedAddon = null
                            }
                        )
                    }

                    items(addonNames, key = { "addon_$it" }) { addon ->
                        val isPinned = pinnedAddons.any { it.equals(addon, ignoreCase = true) }
                        AddonPillChip(
                            label = addon,
                            selected = selectedAddon.equals(addon, ignoreCase = true),
                            pinned = isPinned,
                            accent = accent,
                            onClick = {
                                ZuuvioHaptics.perform(view, Haptic.CLICK)
                                selectedAddon = if (selectedAddon.equals(addon, ignoreCase = true)) null else addon
                            },
                            onLongClick = {
                                ZuuvioHaptics.perform(view, Haptic.CLICK)
                                onTogglePinAddon(addon)
                            }
                        )
                    }
                }
            }

            // 4. Accent "Play best for this device" Banner Card
            val bestTarget = filteredStreams.firstOrNull()
            if (bestTarget != null) {
                item(key = "best_device_cta") {
                    val onAccent = if (accent.luminance() > 0.48f) Color(0xFF0E0E12) else Color.White
                    val bestBadges = StreamRank.badges(bestTarget)
                    val specSummary = buildList {
                        add(bestBadges.qualityLabel)
                        bestBadges.primaryCodec?.let { add(it) }
                        add(bestBadges.instantLabel)
                        bestBadges.langTags.firstOrNull()?.let { add(it) }
                        bestBadges.sizeLabel?.let { add(it) }
                    }.joinToString(" • ")

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = accent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clickable {
                                ZuuvioHaptics.perform(view, Haptic.HEAVY)
                                launchStream(bestTarget, 0L)
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(onAccent.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    tint = onAccent,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "Play best for this device",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = onAccent
                                )
                                Text(
                                    text = specSummary.ifBlank { bestTarget.addonName },
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = onAccent.copy(alpha = 0.82f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // 5. Split Rules Row: [ Sort v ] | [ Filters ]
            item(key = "rules_row") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xFF141418),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .clickable { sortMenuExpanded = true }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        Icons.Default.SwapVert,
                                        contentDescription = null,
                                        tint = NuvioTextSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = sortMode.label,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    Icons.Default.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = NuvioTextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = sortMenuExpanded,
                            onDismissRequest = { sortMenuExpanded = false }
                        ) {
                            StreamSortMode.entries.forEach { mode ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = mode.label,
                                            fontWeight = if (mode == sortMode) FontWeight.Bold else FontWeight.Normal,
                                            color = if (mode == sortMode) accent else NuvioTextPrimary
                                        )
                                    },
                                    onClick = {
                                        sortMode = mode
                                        sortMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (activeRulesCount > 0) accent.copy(alpha = 0.16f) else Color(0xFF141418),
                        border = BorderStroke(
                            1.dp,
                            if (activeRulesCount > 0) accent.copy(alpha = 0.5f) else Color.White.copy(alpha = 0.14f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .clickable {
                                ZuuvioHaptics.perform(view, Haptic.CLICK)
                                showRulesSheet = true
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                Icons.Default.Tune,
                                contentDescription = null,
                                tint = if (activeRulesCount > 0) accent else NuvioTextPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (activeRulesCount > 0) "Filters ($activeRulesCount)" else "Filters",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // 6. Uppercase Stream Count Summary Header
            if (!state.isLoadingStreams || state.streams.isNotEmpty()) {
                item(key = "streams_count") {
                    Text(
                        text = "${filteredStreams.size} OF ${state.streams.size} STREAMS · ${sortMode.headerTag}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.9.sp,
                        color = NuvioTextSecondary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
                    )
                }
            }

            // 7. Loading / Empty / Stream Link Cards
            if (state.isLoadingStreams && state.streams.isEmpty()) {
                item(key = "streams_loading") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(color = accent)
                        Text(
                            text = state.autoResolveStatus ?: "Fetching streams from active sources...",
                            fontSize = 13.sp,
                            color = NuvioTextSecondary
                        )
                    }
                }
            } else if (filteredStreams.isEmpty()) {
                item(key = "streams_empty") {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = NuvioSurface,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (state.streams.isEmpty()) "No streams returned" else "No streams match your rules",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = NuvioTextPrimary
                            )
                            Text(
                                text = if (state.streams.isEmpty()) {
                                    "Try refreshing, or install/enable Stremio addons, CloudStream (.cs3), or JS scrapers in Settings -> Addons."
                                } else {
                                    "Reset active rules in Filters or switch Addon filter to All."
                                },
                                fontSize = 13.sp,
                                color = NuvioTextSecondary
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (state.streams.isNotEmpty()) {
                                    TextButton(onClick = {
                                        selectedAddon = null
                                        ruleResolution = null
                                        ruleCodec = null
                                        ruleLanguage = null
                                        ruleHideCam = true
                                        ruleInstantOnly = false
                                    }) {
                                        Text("Reset Filters")
                                    }
                                }
                                TextButton(onClick = { showDirectUrlDialog = true }) {
                                    Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Direct URL")
                                }
                            }
                        }
                    }
                }
            } else {
                val exactUrlMatchPresent = !lastUsedStreamUrl.isNullOrBlank() && filteredStreams.any { it.url == lastUsedStreamUrl }
                val firstLastAddonUrl = if (!exactUrlMatchPresent && !lastUsedStreamAddon.isNullOrBlank()) {
                    filteredStreams.firstOrNull {
                        it.url != bestDeviceStream?.url && it.addonName.equals(lastUsedStreamAddon, ignoreCase = true)
                    }?.url
                } else null
                itemsIndexed(filteredStreams, key = { idx, s -> "${s.url}_${s.addonName}_$idx" }) { index, stream ->
                    val badges = remember(stream.url) { StreamRank.badges(stream) }
                    val isBestCard = index == 0 && sortMode == StreamSortMode.BEST_MATCH && stream.url == bestDeviceStream?.url
                    val isLastUsed = !isBestCard && (
                        (!lastUsedStreamUrl.isNullOrBlank() && lastUsedStreamUrl == stream.url) ||
                            (firstLastAddonUrl != null && firstLastAddonUrl == stream.url)
                        )
                    NuvioStreamLinkCard(
                        stream = stream,
                        badges = badges,
                        isBestMatch = isBestCard,
                        isLastUsed = isLastUsed,
                        accent = accent,
                        onPlay = {
                            ZuuvioHaptics.perform(view, Haptic.CLICK)
                            launchStream(stream, 0L)
                        },
                        onDownload = {
                            if (item != null) {
                                onDownloadStream(
                                    stream,
                                    item,
                                    state.streamTargetSeason,
                                    state.streamTargetEpisode,
                                    state.streamTargetEpisodeTitle
                                )
                            }
                        },
                        onOpenExternal = {
                            ExternalPlayer.open(
                                c = context,
                                url = stream.url,
                                title = item?.title ?: stream.title,
                                headers = stream.headers,
                                subtitles = stream.subtitles,
                                positionMs = 0L
                            )
                        }
                    )
                }
            }
        }
    }

    // Stream Rules + Direct URL Sheet
    if (showRulesSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showRulesSheet = false },
            sheetState = sheetState,
            containerColor = Color(0xFF101015),
            contentColor = NuvioTextPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Stream Rules & Filters", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    TextButton(onClick = {
                        ruleResolution = null
                        ruleCodec = null
                        ruleLanguage = null
                        ruleHideCam = true
                        ruleInstantOnly = false
                    }) {
                        Text("Reset")
                    }
                }

                // Resolution rule
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Resolution", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = NuvioTextSecondary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(null to "All", "4K" to "4K", "1080p" to "1080p", "720p" to "720p").forEach { (value, label) ->
                            FilterChip(
                                selected = ruleResolution == value,
                                onClick = { ruleResolution = value },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = accent.copy(alpha = 0.25f))
                            )
                        }
                    }
                }

                // Codec rule
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Video Codec", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = NuvioTextSecondary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(null to "All", "H.264" to "H.264", "HEVC" to "HEVC", "AV1" to "AV1").forEach { (value, label) ->
                            FilterChip(
                                selected = ruleCodec == value,
                                onClick = { ruleCodec = value },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = accent.copy(alpha = 0.25f))
                            )
                        }
                    }
                }

                // Audio Language rule
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Audio / Language", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = NuvioTextSecondary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(null to "All", "HI" to "Hindi", "EN" to "English", "Multi" to "Multi").forEach { (value, label) ->
                            FilterChip(
                                selected = ruleLanguage == value,
                                onClick = { ruleLanguage = value },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = accent.copy(alpha = 0.25f))
                            )
                        }
                    }
                }

                // Switches
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Hide CAM / Telesync", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = Color.White)
                        Text("Filter out low-quality camera recordings", fontSize = 12.sp, color = NuvioTextSecondary)
                    }
                    Switch(checked = ruleHideCam, onCheckedChange = { ruleHideCam = it })
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Instant / Cached only", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = Color.White)
                        Text("Hide uncached P2P torrents", fontSize = 12.sp, color = NuvioTextSecondary)
                    }
                    Switch(checked = ruleInstantOnly, onCheckedChange = { ruleInstantOnly = it })
                }

                OutlinedButton(
                    onClick = {
                        showRulesSheet = false
                        showDirectUrlDialog = true
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Play Direct Stream URL")
                }

                Button(
                    onClick = { showRulesSheet = false },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accent),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Apply Rules", fontWeight = FontWeight.Bold, color = Color(0xFF0E0E12))
                }
                Spacer(Modifier.height(6.dp))
            }
        }
    }

    // Direct URL Modal
    if (showDirectUrlDialog) {
        AlertDialog(
            onDismissRequest = { showDirectUrlDialog = false },
            title = { Text("Direct Stream URL") },
            text = {
                OutlinedTextField(
                    value = directUrlInput,
                    onValueChange = { directUrlInput = it },
                    label = { Text("https://... (.mp4 / .m3u8 / .mkv / magnet:)") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = directUrlInput.trim()
                        if (trimmed.isNotEmpty()) {
                            showDirectUrlDialog = false
                            launchStream(
                                StreamSource(
                                    title = "Direct Stream",
                                    url = trimmed,
                                    addonName = "Direct",
                                    quality = "Direct",
                                    isTorrent = trimmed.startsWith("magnet:", ignoreCase = true)
                                ),
                                0L
                            )
                        }
                    }
                ) { Text("Play") }
            },
            dismissButton = {
                TextButton(onClick = { showDirectUrlDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AddonPillChip(
    label: String,
    selected: Boolean,
    pinned: Boolean = false,
    accent: Color,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null
) {
    Surface(
        shape = CircleShape,
        color = if (selected) accent else Color(0xFF18181D),
        border = BorderStroke(
            width = 1.dp,
            color = when {
                selected -> accent
                pinned -> accent.copy(alpha = 0.55f)
                else -> Color.White.copy(alpha = 0.14f)
            }
        ),
        modifier = Modifier
            .height(38.dp)
            .clip(CircleShape)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(horizontal = 14.dp)
        ) {
            if (pinned) {
                Icon(
                    imageVector = Icons.Default.PushPin,
                    contentDescription = "Pinned source",
                    tint = if (selected) Color(0xFF0E0E12) else accent,
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (selected) Color(0xFF0E0E12) else Color.White,
                maxLines = 1
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NuvioStreamLinkCard(
    stream: StreamSource,
    badges: StreamBadges,
    isBestMatch: Boolean,
    isLastUsed: Boolean,
    accent: Color,
    onPlay: () -> Unit,
    onDownload: () -> Unit,
    onOpenExternal: () -> Unit
) {
    val addonNameClean = stream.addonName.ifBlank { "Source" }
    val monogram = addonNameClean.firstOrNull()?.uppercaseChar()?.toString() ?: "S"
    val cardBrush = if (isBestMatch) {
        Brush.verticalGradient(
            listOf(
                accent.copy(alpha = 0.16f),
                Color(0xFF101016)
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(
                Color(0xFF111117),
                Color(0xFF0C0C10)
            )
        )
    }
    val cardBorder = if (isBestMatch) accent.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.10f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(cardBrush)
            .border(1.dp, cardBorder, RoundedCornerShape(18.dp))
            .clickable(onClick = onPlay)
            .padding(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Card Header Row: "$Addon $Quality" + "Best match" or gold "LAST USED"
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "$addonNameClean ${badges.qualityLabel}",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (isBestMatch) {
                    Surface(
                        shape = CircleShape,
                        color = accent
                    ) {
                        Text(
                            text = "Best match",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0E0E12),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                } else if (isLastUsed) {
                    Surface(
                        shape = CircleShape,
                        color = NuvioAccentGold
                    ) {
                        Text(
                            text = "LAST USED",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.4.sp,
                            color = Color(0xFF0E0E12),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            // Two-Column Body: Left multi-line stream info + Right Addon Monogram & quick actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val infoBody = remember(stream.title, stream.description, badges.sizeLabel) {
                    val merged = listOf(stream.title.trim(), stream.description.trim())
                        .filter { it.isNotBlank() }
                        .distinct()
                        .joinToString("\n")
                    merged.ifBlank { addonNameClean }
                }

                Text(
                    text = infoBody,
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp,
                    color = Color(0xFFD5D7E0),
                    maxLines = 5,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.width(64.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .border(1.5.dp, Color(0xFFE5484D), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = monogram,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFE5484D)
                        )
                    }
                    Text(
                        text = addonNameClean,
                        fontSize = 11.sp,
                        color = NuvioTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!stream.isExternal && !stream.isTorrent) {
                            IconButton(
                                onClick = onDownload,
                                modifier = Modifier.size(26.dp)
                            ) {
                                Icon(
                                    Icons.Default.Download,
                                    contentDescription = "Download",
                                    tint = NuvioTextSecondary,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = onOpenExternal,
                            modifier = Modifier.size(26.dp)
                        ) {
                            Icon(
                                Icons.Default.OpenInNew,
                                contentDescription = "External Player",
                                tint = NuvioTextSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }

            // Bottom Tech Spec Row (Quality pill, Codec, Surround, Format, Size/Lang/Seeds)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(top = 2.dp)
            ) {
                val qBg = when (badges.qualityLabel) {
                    "4K", "2K" -> Color(0xFFF5C518)
                    "1080p" -> Color(0xFF4ADE80)
                    "720p" -> Color(0xFF38BDF8)
                    else -> Color(0xFFA0A3B0)
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = qBg
                ) {
                    Text(
                        text = badges.qualityLabel,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF0A0A0E),
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }

                badges.primaryCodec?.let { codec ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val cTint = when (codec) {
                            "H.264" -> Color(0xFF4ADE80)
                            "HEVC" -> Color(0xFF38BDF8)
                            else -> Color(0xFFF5C518)
                        }
                        Text(
                            text = codec,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = cTint
                        )
                    }
                }

                badges.surroundTag?.let { audio ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Default.GraphicEq,
                            contentDescription = null,
                            tint = Color(0xFF4ADE80),
                            modifier = Modifier.size(14.dp)
                        )
                        Column {
                            Text(
                                text = audio,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                lineHeight = 11.sp
                            )
                            Text(
                                text = "SURROUND",
                                fontSize = 8.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF4ADE80),
                                lineHeight = 9.sp
                            )
                        }
                    }
                }

                badges.sourceFormat?.let { fmt ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            Icons.Default.CloudQueue,
                            contentDescription = null,
                            tint = Color(0xFF38BDF8),
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = fmt,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF38BDF8)
                        )
                    }
                }

                badges.sizeLabel?.let { sz ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            Icons.Default.Description,
                            contentDescription = null,
                            tint = Color(0xFF4ADE80),
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = sz,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }

                if (badges.seeds >= 0) {
                    Text(
                        text = "${badges.seeds} seeds",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (badges.seeds >= 10) Color(0xFF4ADE80) else Color(0xFFFF9F0A)
                    )
                }

                badges.langTags.take(2).forEach { lang ->
                    Surface(
                        shape = RoundedCornerShape(5.dp),
                        color = Color.White.copy(alpha = 0.08f)
                    ) {
                        Text(
                            text = lang,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun formatResumeClock(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val h = totalSec / 3600L
    val m = (totalSec % 3600L) / 60L
    val s = totalSec % 60L
    return if (h > 0L) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}
