package com.zuuvio.app.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.Power
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.RoundedCorner
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.ViewModule
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zuuvio.app.R
import com.zuuvio.app.data.reikai.CrashGuard
import com.zuuvio.app.data.reikai.ExternalPlayer
import com.zuuvio.app.data.reikai.StreamLang
import com.zuuvio.app.data.remote.TraktDeviceCodeResponse
import com.zuuvio.app.model.AccentPreset
import com.zuuvio.app.model.AppFont
import com.zuuvio.app.model.AppSettings
import com.zuuvio.app.model.AspectMode
import com.zuuvio.app.model.BufferPreset
import com.zuuvio.app.model.CardStyle
import com.zuuvio.app.model.CatalogRowConfig
import com.zuuvio.app.model.HeroStyle
import com.zuuvio.app.model.LayoutMode
import com.zuuvio.app.model.RowPlacement
import com.zuuvio.app.model.SubtitleColorPreset
import com.zuuvio.app.model.UserProfile
import com.zuuvio.app.ui.components.rememberNuvioSafeBottomPadding
import com.zuuvio.app.ui.theme.NuvioBorder
import com.zuuvio.app.ui.theme.NuvioSurface
import com.zuuvio.app.ui.theme.NuvioSurfaceElevated
import com.zuuvio.app.ui.theme.NuvioTextPrimary
import com.zuuvio.app.ui.theme.NuvioTextSecondary

private enum class SettingsPage(
    val title: String,
    val parent: SettingsPage?
) {
    ROOT("Settings", null),
    ACCOUNT("Account", ROOT),
    APPEARANCE("Appearance", ROOT),
    LAYOUT("Layout", ROOT),
    HOMESCREEN("Home Layout", LAYOUT),
    CONTINUE_WATCHING("Continue Watching", LAYOUT),
    POSTER_CUSTOMIZATION("Poster Card Style", LAYOUT),
    STREAMS("Streams", LAYOUT),
    META_SCREEN("Detail Page", LAYOUT),
    CONTENT_DISCOVERY("Content & Discovery", ROOT),
    CATALOGS("Catalogs", CONTENT_DISCOVERY),
    PLAYBACK("Playback", ROOT),
    DOWNLOADS("Downloads", ROOT),
    INTEGRATIONS("Integrations", ROOT),
    TRACKING("Tracking", ROOT),
    NOTIFICATIONS("Notifications", ROOT),
    ADVANCED("Advanced", ROOT),
    DEBUG_LOGS("Debug Logs", ADVANCED),
    ABOUT("About", ROOT),
    LICENSES("Licenses & Attribution", ABOUT),
    ENHANCED("Enhanced", ROOT)
}

private data class SettingsSearchEntry(
    val title: String,
    val description: String,
    val contextLabel: String,
    val icon: ImageVector,
    val page: SettingsPage
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    activeProfile: UserProfile,
    addonsCount: Int,
    settings: AppSettings,
    statusMessage: String?,
    exportedBackupJson: String?,
    traktDeviceCode: TraktDeviceCodeResponse?,
    traktAuthStatus: String?,
    onSaveSettings: (AppSettings) -> Unit,
    onResetSettings: () -> Unit,
    onStartTraktPairing: () -> Unit,
    onVerifyTraktPairing: () -> Unit,
    onDisconnectTrakt: () -> Unit,
    onOpenProfiles: () -> Unit,
    onOpenAddons: () -> Unit,
    onOpenCloudStream: () -> Unit = onOpenAddons,
    onOpenPlugins: () -> Unit = onOpenAddons,
    onClearHistory: () -> Unit,
    onClearImageCache: (Context) -> Unit,
    onExportBackup: () -> Unit,
    onDismissExportedBackup: () -> Unit,
    onImportBackup: (String) -> Unit,
    catalogConfigs: List<CatalogRowConfig> = emptyList(),
    onRefreshCatalogs: () -> Unit = {},
    onToggleCatalogEnabled: (String) -> Unit = {},
    onToggleCatalogHeroSource: (String) -> Unit = {},
    onSetCatalogPlacement: (String, RowPlacement) -> Unit = { _, _ -> },
    onRenameCatalog: (String, String) -> Unit = { _, _ -> },
    onMoveCatalog: (String, Int) -> Unit = { _, _ -> },
    onResetCatalogs: () -> Unit = {},
    onResetSourceHealth: () -> Unit = {},
    onClearContinueWatchingCache: () -> Unit = onClearHistory,
    onClearMetadataCache: (Context) -> Unit = onClearImageCache,
    onSendTestNotification: (Context) -> Unit = {},
    onOpenLibrary: () -> Unit = {},
    onBack: () -> Unit,
    onDismissStatusMessage: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val accent = MaterialTheme.colorScheme.primary
    val bgColor = MaterialTheme.colorScheme.background

    var page by remember { mutableStateOf(SettingsPage.ROOT) }
    var searchQuery by remember { mutableStateOf("") }
    var showKeysDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var renamingRow by remember { mutableStateOf<CatalogRowConfig?>(null) }
    var showCustomAccentDialog by remember { mutableStateOf(false) }
    var enhancedCategory by remember { mutableStateOf("All") }
    var debugRefreshTick by remember { mutableIntStateOf(0) }

    BackHandler(enabled = page != SettingsPage.ROOT || searchQuery.isNotBlank()) {
        when {
            searchQuery.isNotBlank() -> searchQuery = ""
            page.parent != null -> page = page.parent!!
            else -> onBack()
        }
    }

    val searchIndex = remember {
        listOf(
            SettingsSearchEntry("Account", "Active profile, lock & sync status", "You", Icons.Rounded.AccountCircle, SettingsPage.ACCOUNT),
            SettingsSearchEntry("Theme & Accent", "Choose theme color swatch or custom hex", "Appearance - THEME", Icons.Rounded.Palette, SettingsPage.APPEARANCE),
            SettingsSearchEntry("AMOLED Black", "Use pure black backgrounds for OLED screens.", "Appearance - DISPLAY", Icons.Rounded.Palette, SettingsPage.APPEARANCE),
            SettingsSearchEntry("Dynamic background color", "Tint the home screen with a soft gradient built from the featured artwork's colours.", "Appearance - DISPLAY", Icons.Rounded.Palette, SettingsPage.APPEARANCE),
            SettingsSearchEntry("Catalog accent underline", "Show a small accent-colored bar under each catalog title on the home screen, matching your theme.", "Appearance - DISPLAY", Icons.Rounded.Palette, SettingsPage.APPEARANCE),
            SettingsSearchEntry("Navigation Bar & Layout", "Navigation style and screen density", "Appearance - DISPLAY", Icons.Rounded.GridView, SettingsPage.APPEARANCE),
            SettingsSearchEntry("App Font", "Choose typography font family", "Appearance - DISPLAY", Icons.Rounded.Description, SettingsPage.APPEARANCE),
            SettingsSearchEntry("Home Layout", "Adjust home layout, content visibility, and poster behavior", "Layout - HOME", Icons.Rounded.Dashboard, SettingsPage.HOMESCREEN),
            SettingsSearchEntry("Continue Watching", "Continue Watching visibility, thumbnails and resume prompt", "Layout - HOME", Icons.Rounded.History, SettingsPage.CONTINUE_WATCHING),
            SettingsSearchEntry("Poster Card Style", "Tune card width, corner radius, landscape mode, and hide labels", "Layout - HOME", Icons.Rounded.RoundedCorner, SettingsPage.POSTER_CUSTOMIZATION),
            SettingsSearchEntry("Streams", "Stream result display and badge rules.", "Layout - STREAMS", Icons.AutoMirrored.Rounded.ViewList, SettingsPage.STREAMS),
            SettingsSearchEntry("Detail Page", "Settings for the detail and episode screens.", "Layout - DETAIL PAGE", Icons.Rounded.Description, SettingsPage.META_SCREEN),
            SettingsSearchEntry("Recent Searches", "Save recent searches and show them when the search bar is focused.", "Content & Discovery - SEARCH", Icons.Rounded.Search, SettingsPage.CONTENT_DISCOVERY),
            SettingsSearchEntry("Addons", "Install, remove, refresh, and sort your content sources.", "Content & Discovery - SOURCES", Icons.Rounded.Extension, SettingsPage.CONTENT_DISCOVERY),
            SettingsSearchEntry("Plugins", "Install JavaScript scraper repositories and test providers internally.", "Content & Discovery - SOURCES", Icons.Rounded.Power, SettingsPage.CONTENT_DISCOVERY),
            SettingsSearchEntry("CloudStream", "Install CloudStream CS3 repositories, search providers, and manage CloudStream sources.", "Content & Discovery - SOURCES", Icons.Rounded.Power, SettingsPage.CONTENT_DISCOVERY),
            SettingsSearchEntry("Catalogs", "Choose, rename, and reorder the catalogs and collections shown on Home.", "Content & Discovery - HOME", Icons.Rounded.ViewModule, SettingsPage.CATALOGS),
            SettingsSearchEntry("Playback", "Player, subtitles, audio, skip segments and auto-play", "Media", Icons.Rounded.PlayArrow, SettingsPage.PLAYBACK),
            SettingsSearchEntry("Subtitles & OpenSubtitles", "Subtitle font size, color, delay and OpenSubtitles REST lookup", "Playback - SUBTITLE AND AUDIO", Icons.Rounded.Subtitles, SettingsPage.PLAYBACK),
            SettingsSearchEntry("Skip Segments", "Auto-skip intro and outro timestamps", "Playback - SKIP SEGMENTS", Icons.Rounded.FastForward, SettingsPage.PLAYBACK),
            SettingsSearchEntry("P2P Streaming", "Allow peer-to-peer (torrent) streams", "Playback - P2P STREAMING", Icons.Rounded.Hub, SettingsPage.PLAYBACK),
            SettingsSearchEntry("Downloads", "Manage your downloaded movies and episodes.", "Media", Icons.Rounded.Download, SettingsPage.DOWNLOADS),
            SettingsSearchEntry("TMDB Enrichment", "TMDB metadata, cast and API key settings", "Integrations", Icons.Rounded.Link, SettingsPage.INTEGRATIONS),
            SettingsSearchEntry("MDBList & OMDb Ratings", "External ratings API keys", "Integrations", Icons.Rounded.Link, SettingsPage.INTEGRATIONS),
            SettingsSearchEntry("Tracking", "Connect tracking providers (Trakt, Simkl) and choose sync rules.", "Services", Icons.Rounded.Sync, SettingsPage.TRACKING),
            SettingsSearchEntry("Notifications", "Manage episode release alerts and send a test notification.", "System", Icons.Rounded.Notifications, SettingsPage.NOTIFICATIONS),
            SettingsSearchEntry("Remember Last Profile", "Open the last selected profile at startup. A locked profile still asks for its PIN.", "Advanced - STARTUP", Icons.Rounded.Build, SettingsPage.ADVANCED),
            SettingsSearchEntry("Backup & Restore", "Export and import your full configuration as JSON", "Advanced - BACKUP", Icons.Rounded.Backup, SettingsPage.ADVANCED),
            SettingsSearchEntry("Clear Metadata Cache", "Remove cached posters, genres and artwork, then fetch them again", "Advanced - CACHE", Icons.Rounded.CleaningServices, SettingsPage.ADVANCED),
            SettingsSearchEntry("Debug Logs", "View, copy, or clear in-app debug logs", "Advanced - DEBUGGING", Icons.Rounded.BugReport, SettingsPage.DEBUG_LOGS),
            SettingsSearchEntry("About & Licenses", "App info, open-source attributions and privacy notes", "System", Icons.Rounded.Info, SettingsPage.ABOUT),
            SettingsSearchEntry("Enhanced", "Smart Shelf Composer, Quiet Home, Volume Boost (200%), Player HUD & Diagnostics", "Enhanced", Icons.Rounded.AutoAwesome, SettingsPage.ENHANCED),
            SettingsSearchEntry("Smart Shelf Composer", "Editorial 'Picked For You' shelf from library & history", "Enhanced - HOME", Icons.Rounded.AutoAwesome, SettingsPage.ENHANCED),
            SettingsSearchEntry("Volume Boost (Up to 200%)", "Software audio loudness amplifier inside player", "Enhanced - PLAYER", Icons.Rounded.AutoAwesome, SettingsPage.ENHANCED),
            SettingsSearchEntry("Player HUD & Hidden Buttons", "Status overlay, Next Episode button & hide lock/PiP/speed/resize", "Enhanced - PLAYER", Icons.Rounded.AutoAwesome, SettingsPage.ENHANCED),
            SettingsSearchEntry("Background Stream Prefetch", "Pre-warm addons, CS3 & JS scrapers when opening details", "Enhanced - SYSTEM", Icons.Rounded.AutoAwesome, SettingsPage.ENHANCED)
        )
    }

    val matchingSearchResults = remember(searchQuery, searchIndex) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) emptyList()
        else searchIndex.filter {
            it.title.lowercase().contains(q) ||
                it.description.lowercase().contains(q) ||
                it.contextLabel.lowercase().contains(q)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
            .statusBarsPadding()
    ) {
        // Nuvio Header Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, top = 10.dp, end = 16.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF14141A))
                    .border(0.75.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                    .clickable {
                        if (page == SettingsPage.ROOT) {
                            if (searchQuery.isNotBlank()) searchQuery = "" else onBack()
                        } else {
                            page = page.parent ?: SettingsPage.ROOT
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = page.title,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (page == SettingsPage.CATALOGS) {
                IconButton(onClick = onRefreshCatalogs) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh", tint = NuvioTextPrimary)
                }
            }
        }

        // Auto-dismissing status banner
        AnimatedVisibility(visible = !statusMessage.isNullOrBlank()) {
            Surface(
                color = accent.copy(alpha = 0.16f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(0.75.dp, accent.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp)
                    .clickable(onClick = onDismissStatusMessage)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = statusMessage.orEmpty(),
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(Icons.Rounded.Close, contentDescription = "Dismiss", tint = NuvioTextSecondary, modifier = Modifier.size(16.dp))
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 6.dp,
                bottom = rememberNuvioSafeBottomPadding(36.dp)
            ),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            if (page == SettingsPage.ROOT) {
                // Search settings...
                item(key = "settings_search") {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search settings...", color = NuvioTextSecondary) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = NuvioTextSecondary) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Rounded.Clear, contentDescription = "Clear", tint = NuvioTextSecondary)
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (searchQuery.isNotBlank()) {
                    if (matchingSearchResults.isEmpty()) {
                        item(key = "search_empty") {
                            NuvioSettingsGroup {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("No settings found.", color = NuvioTextSecondary, fontSize = 14.sp)
                                }
                            }
                        }
                    } else {
                        item(key = "search_results") {
                            NuvioSettingsSection(title = "RESULTS") {
                                NuvioSettingsGroup {
                                    matchingSearchResults.forEachIndexed { idx, entry ->
                                        if (idx > 0) NuvioSettingsDivider()
                                        NuvioNavigationRow(
                                            title = entry.title,
                                            description = "${entry.description}\n${entry.contextLabel}",
                                            icon = entry.icon,
                                            onClick = {
                                                searchQuery = ""
                                                if (entry.title == "Addons" || entry.title == "Plugins" || entry.title == "CloudStream") {
                                                    onOpenAddons()
                                                } else if (entry.title == "Switch Profile") {
                                                    onOpenProfiles()
                                                } else {
                                                    page = entry.page
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Exact 6 Nuvio Root Category Groups
                    item(key = "group_you") {
                        NuvioSettingsGroup {
                            NuvioNavigationRow(
                                title = "Account",
                                description = "Account and sync status",
                                icon = Icons.Rounded.AccountCircle,
                                onClick = { page = SettingsPage.ACCOUNT }
                            )
                            NuvioSettingsDivider()
                            NuvioNavigationRow(
                                title = "Switch Profile",
                                description = "Change to a different profile.",
                                icon = Icons.Rounded.People,
                                onClick = onOpenProfiles
                            )
                        }
                    }

                    item(key = "group_look") {
                        NuvioSettingsGroup {
                            NuvioNavigationRow(
                                title = "Appearance",
                                description = "Themes, app icon, and language",
                                icon = Icons.Rounded.Palette,
                                onClick = { page = SettingsPage.APPEARANCE }
                            )
                            NuvioSettingsDivider()
                            NuvioNavigationRow(
                                title = "Layout",
                                description = "Home, streams, collections, and detail pages",
                                icon = Icons.Rounded.GridView,
                                onClick = { page = SettingsPage.LAYOUT }
                            )
                        }
                    }

                    item(key = "group_watch") {
                        NuvioSettingsGroup {
                            NuvioNavigationRow(
                                title = "Content & Discovery",
                                description = "Manage addons and discovery sources.",
                                icon = Icons.Rounded.Explore,
                                onClick = { page = SettingsPage.CONTENT_DISCOVERY }
                            )
                            NuvioSettingsDivider()
                            NuvioNavigationRow(
                                title = "Playback",
                                description = "Player, subtitles, and auto-play",
                                icon = Icons.Rounded.PlayArrow,
                                onClick = { page = SettingsPage.PLAYBACK }
                            )
                            NuvioSettingsDivider()
                            NuvioNavigationRow(
                                title = "Downloads",
                                description = "Manage your downloaded movies and episodes.",
                                icon = Icons.Rounded.Download,
                                onClick = { page = SettingsPage.DOWNLOADS }
                            )
                        }
                    }

                    item(key = "group_services") {
                        NuvioSettingsGroup {
                            NuvioNavigationRow(
                                title = "Integrations",
                                description = "Manage available integrations",
                                icon = Icons.Rounded.Link,
                                onClick = { page = SettingsPage.INTEGRATIONS }
                            )
                            NuvioSettingsDivider()
                            NuvioNavigationRow(
                                title = "Tracking",
                                description = "Connect tracking providers and choose which one powers your Library and Continue Watching.",
                                icon = Icons.Rounded.Sync,
                                onClick = { page = SettingsPage.TRACKING }
                            )
                        }
                    }

                    item(key = "group_system") {
                        NuvioSettingsGroup {
                            NuvioNavigationRow(
                                title = "Notifications",
                                description = "Manage episode release alerts and send a test notification.",
                                icon = Icons.Rounded.Notifications,
                                onClick = { page = SettingsPage.NOTIFICATIONS }
                            )
                            NuvioSettingsDivider()
                            NuvioNavigationRow(
                                title = "Advanced",
                                description = "Startup and profile behavior.",
                                icon = Icons.Rounded.Build,
                                onClick = { page = SettingsPage.ADVANCED }
                            )
                            NuvioSettingsDivider()
                            NuvioNavigationRow(
                                title = "About",
                                description = "App info, updates, and acknowledgements",
                                icon = Icons.Rounded.Info,
                                onClick = { page = SettingsPage.ABOUT }
                            )
                        }
                    }

                    item(key = "group_enhanced") {
                        NuvioSettingsGroup {
                            NuvioNavigationRow(
                                title = "Enhanced",
                                description = "Premium controls, homepage intelligence, backup and import.",
                                icon = Icons.Rounded.AutoAwesome,
                                onClick = { page = SettingsPage.ENHANCED }
                            )
                        }
                    }
                }
            }

            // =========================================================================
            // ACCOUNT PAGE
            // =========================================================================
            if (page == SettingsPage.ACCOUNT) {
                item {
                    NuvioSettingsSection(title = "PROFILE & SYNC STATUS") {
                        NuvioSettingsGroup {
                            NuvioNavigationRow(
                                title = activeProfile.name,
                                description = buildString {
                                    append(if (activeProfile.isKids) "Kids profile" else "Active profile")
                                    if (activeProfile.isPinLocked) append(" • PIN protected")
                                    append(" • $addonsCount active sources · Tap to switch or manage PIN")
                                },
                                icon = Icons.Rounded.AccountCircle,
                                onClick = onOpenProfiles
                            )
                            NuvioSettingsDivider()
                            NuvioNavigationRow(
                                title = "Trakt Account",
                                description = if (settings.traktSyncEnabled) {
                                    "Connected${if (settings.traktUsername.isNotBlank()) " as @${settings.traktUsername}" else ""}"
                                } else "Not connected",
                                icon = Icons.Rounded.Sync,
                                onClick = { page = SettingsPage.TRACKING }
                            )
                        }
                    }
                }
            }

            // =========================================================================
            // APPEARANCE PAGE (Word-for-word Nuvio)
            // =========================================================================
            if (page == SettingsPage.APPEARANCE) {
                item {
                    NuvioSettingsSection(title = "THEME") {
                        NuvioSettingsGroup {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text("Accent Theme", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Color.White)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    AccentPreset.entries.forEach { preset ->
                                        val selected = settings.accentPreset == preset && settings.customAccentHex.isBlank()
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .background(Color(preset.colorHex))
                                                .border(
                                                    width = if (selected) 2.5.dp else 1.dp,
                                                    color = if (selected) Color.White else Color.White.copy(alpha = 0.25f),
                                                    shape = CircleShape
                                                )
                                                .clickable {
                                                    onSaveSettings(settings.copy(accentPreset = preset, customAccentHex = ""))
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (selected) {
                                                Icon(
                                                    Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    tint = if (Color(preset.colorHex).luminance() > 0.55f) Color.Black else Color.White,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                    FilterChip(
                                        selected = settings.customAccentHex.isNotBlank(),
                                        onClick = { showCustomAccentDialog = true },
                                        label = {
                                            Text(
                                                if (settings.customAccentHex.isNotBlank()) settings.customAccentHex.uppercase() else "Custom Hex"
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    NuvioSettingsSection(title = "DISPLAY") {
                        NuvioSettingsGroup {
                            NuvioSwitchRow(
                                title = "AMOLED Black",
                                description = "Use pure black backgrounds for OLED screens.",
                                checked = settings.amoledBlack,
                                onCheckedChange = { onSaveSettings(settings.copy(amoledBlack = it)) }
                            )
                            NuvioSettingsDivider(hasIcon = false)
                            NuvioSwitchRow(
                                title = "Dynamic background color",
                                description = "Tint the home screen with a soft gradient built from the featured artwork's colours.",
                                checked = settings.dynamicArtworkBackground,
                                onCheckedChange = { onSaveSettings(settings.copy(dynamicArtworkBackground = it)) }
                            )
                            NuvioSettingsDivider(hasIcon = false)
                            NuvioSwitchRow(
                                title = "Catalog accent underline",
                                description = "Show a small accent-colored bar under each catalog title on the home screen, matching your theme.",
                                checked = settings.showCatalogAccent,
                                onCheckedChange = { onSaveSettings(settings.copy(showCatalogAccent = it)) }
                            )
                            NuvioSettingsDivider(hasIcon = false)
                            NuvioSwitchRow(
                                title = "Liquid Glass & Blur Effects",
                                description = "Use translucent frosted blur on floating controls and navigation bar",
                                checked = settings.enableBlurEffects,
                                onCheckedChange = { onSaveSettings(settings.copy(enableBlurEffects = it)) }
                            )
                            NuvioSettingsDivider(hasIcon = false)
                            NuvioSwitchRow(
                                title = "Haptic Feedback",
                                description = "Tactile vibration response on taps and actions",
                                checked = settings.enableHaptics,
                                onCheckedChange = { onSaveSettings(settings.copy(enableHaptics = it)) }
                            )
                            NuvioSettingsDivider(hasIcon = false)
                            NuvioChipGroupRow(
                                title = "Navigation Bar & Layout Mode",
                                description = "Adapt interface layout for mobile or TV displays",
                                items = LayoutMode.entries,
                                selected = settings.layoutMode,
                                labelOf = { it.label },
                                onSelect = { onSaveSettings(settings.copy(layoutMode = it)) }
                            )
                            NuvioSettingsDivider(hasIcon = false)
                            NuvioChipGroupRow(
                                title = "App Font",
                                description = "Choose display & body typography",
                                items = AppFont.entries,
                                selected = settings.appFont,
                                labelOf = { it.label },
                                onSelect = { onSaveSettings(settings.copy(appFont = it)) }
                            )
                        }
                    }
                }
            }

            // =========================================================================
            // LAYOUT PAGE (Word-for-word Nuvio)
            // =========================================================================
            if (page == SettingsPage.LAYOUT) {
                item {
                    NuvioSettingsSection(title = "HOME") {
                        NuvioSettingsGroup {
                            NuvioNavigationRow(
                                title = "Home Layout",
                                description = "Adjust home layout, content visibility, and poster behavior",
                                onClick = { page = SettingsPage.HOMESCREEN }
                            )
                            NuvioSettingsDivider(hasIcon = false)
                            NuvioNavigationRow(
                                title = "Continue Watching",
                                description = "Card thumbnails, resume prompt and visibility",
                                onClick = { page = SettingsPage.CONTINUE_WATCHING }
                            )
                            NuvioSettingsDivider(hasIcon = false)
                            NuvioNavigationRow(
                                title = "Poster Card Style",
                                description = "Tune card width and corner radius.",
                                onClick = { page = SettingsPage.POSTER_CUSTOMIZATION }
                            )
                        }
                    }
                }

                item {
                    NuvioSettingsSection(title = "STREAMS") {
                        NuvioSettingsGroup {
                            NuvioNavigationRow(
                                title = "Streams",
                                description = "Stream result display and badge URL rules.",
                                onClick = { page = SettingsPage.STREAMS }
                            )
                        }
                    }
                }

                item {
                    NuvioSettingsSection(title = "DETAIL PAGE") {
                        NuvioSettingsGroup {
                            NuvioNavigationRow(
                                title = "Detail Page",
                                description = "Settings for the detail and episode screens.",
                                onClick = { page = SettingsPage.META_SCREEN }
                            )
                        }
                    }
                }
            }

            // =========================================================================
            // HOMESCREEN LAYOUT PAGE
            // =========================================================================
            if (page == SettingsPage.HOMESCREEN) {
                item {
                    NuvioSettingsSection(title = "HERO") {
                        NuvioSettingsGroup {
                            NuvioSwitchRow(
                                title = "Show Hero Section",
                                description = "Display featured movies & series spotlight at top of Home",
                                checked = settings.showHeroBanner,
                                onCheckedChange = { onSaveSettings(settings.copy(showHeroBanner = it)) }
                            )
                            NuvioSettingsDivider(hasIcon = false)
                            NuvioChipGroupRow(
                                title = "Hero Style",
                                description = "Choose full-bleed spotlight or framed card",
                                items = HeroStyle.entries,
                                selected = settings.heroStyle,
                                labelOf = { it.label },
                                onSelect = { onSaveSettings(settings.copy(heroStyle = it)) }
                            )
                            NuvioSettingsDivider(hasIcon = false)
                            NuvioSwitchRow(
                                title = "Show Hero Overview",
                                description = "Show plot synopsis under hero title",
                                checked = settings.showHeroOverview,
                                onCheckedChange = { onSaveSettings(settings.copy(showHeroOverview = it)) }
                            )
                            NuvioSettingsDivider(hasIcon = false)
                            NuvioSwitchRow(
                                title = "Show NEW / SOON Release Tags",
                                description = "Highlight current-year and upcoming releases",
                                checked = settings.showNewSoonTags,
                                onCheckedChange = { onSaveSettings(settings.copy(showNewSoonTags = it)) }
                            )
                            NuvioSettingsDivider(hasIcon = false)
                            NuvioSwitchRow(
                                title = "Show Rating Badges",
                                description = "Show IMDb score pills on hero & poster cards",
                                checked = settings.showRatingBadges,
                                onCheckedChange = { onSaveSettings(settings.copy(showRatingBadges = it)) }
                            )
                        }
                    }
                }

                item {
                    NuvioSettingsSection(title = "CATALOGS") {
                        NuvioSettingsGroup {
                            NuvioSwitchRow(
                                title = "Follow Addons Order",
                                description = "Keep catalogs in the exact order returned by addons",
                                checked = settings.followAddonsOrder,
                                onCheckedChange = { onSaveSettings(settings.copy(followAddonsOrder = it)) }
                            )
                            NuvioSettingsDivider(hasIcon = false)
                            NuvioSwitchRow(
                                title = "Hide Unreleased Content",
                                description = "Filter out titles whose release year is in the future",
                                checked = settings.hideUnreleasedContent,
                                onCheckedChange = { onSaveSettings(settings.copy(hideUnreleasedContent = it)) }
                            )
                            NuvioSettingsDivider(hasIcon = false)
                            NuvioNavigationRow(
                                title = "Manage Home Catalogs",
                                description = "Enable, rename, pin and reorder Home catalog rows",
                                onClick = { page = SettingsPage.CATALOGS }
                            )
                        }
                    }
                }
            }

            // =========================================================================
            // CONTINUE WATCHING PAGE
            // =========================================================================
            if (page == SettingsPage.CONTINUE_WATCHING) {
                item {
                    NuvioSettingsSection(title = "VISIBILITY") {
                        NuvioSettingsGroup {
                            NuvioSwitchRow(
                                title = "Show Continue Watching",
                                description = "Show the Continue Watching rail on the Home screen.",
                                checked = settings.showContinueWatching,
                                onCheckedChange = { onSaveSettings(settings.copy(showContinueWatching = it)) }
                            )
                        }
                    }
                }

                item {
                    NuvioSettingsSection(title = "UP NEXT BEHAVIOR") {
                        NuvioSettingsGroup {
                            NuvioSwitchRow(
                                title = "Use Episode Thumbnails",
                                description = "Prefer episode stills when available instead of series backdrop",
                                checked = settings.cwUseEpisodeThumbnails,
                                onCheckedChange = { onSaveSettings(settings.copy(cwUseEpisodeThumbnails = it)) }
                            )
                            NuvioSettingsDivider(hasIcon = false)
                            NuvioSwitchRow(
                                title = "Show Resume Prompt on Launch",
                                description = "Offer quick resume when reopening unfinished titles",
                                checked = settings.cwResumePromptOnLaunch,
                                onCheckedChange = { onSaveSettings(settings.copy(cwResumePromptOnLaunch = it)) }
                            )
                            NuvioSettingsDivider(hasIcon = false)
                            NuvioNavigationRow(
                                title = "Clear Continue Watching Cache",
                                description = "Remove cached Continue Watching progress for this profile",
                                onClick = onClearContinueWatchingCache
                            )
                        }
                    }
                }
            }

            // =========================================================================
            // POSTER CUSTOMIZATION PAGE (with Live Preview!)
            // =========================================================================
            if (page == SettingsPage.POSTER_CUSTOMIZATION) {
                item {
                    NuvioSettingsSection(
                        title = "POSTER CARD STYLE",
                        actionLabel = "Reset",
                        onActionClick = {
                            onSaveSettings(
                                settings.copy(
                                    cardStyle = CardStyle.POSTER,
                                    posterWidthDp = 122,
                                    posterCornerRadiusDp = 18,
                                    hideCardLabels = false
                                )
                            )
                        }
                    ) {
                        NuvioSettingsGroup {
                            NuvioSwitchRow(
                                title = "Landscape Posters",
                                description = "Switch poster cards from portrait (2:3) to wide 16:9 frames",
                                checked = settings.cardStyle == CardStyle.LANDSCAPE,
                                onCheckedChange = {
                                    onSaveSettings(settings.copy(cardStyle = if (it) CardStyle.LANDSCAPE else CardStyle.POSTER))
                                }
                            )
                            NuvioSettingsDivider(hasIcon = false)
                            NuvioChipGroupRow(
                                title = "Width",
                                description = "Adjust poster width across Home, Search & Library",
                                items = listOf(104, 114, 122, 136, 150),
                                selected = settings.posterWidthDp,
                                labelOf = {
                                    when (it) {
                                        104 -> "Dense (104dp)"
                                        114 -> "Compact (114dp)"
                                        122 -> "Standard (122dp)"
                                        136 -> "Balanced (136dp)"
                                        else -> "Large (150dp)"
                                    }
                                },
                                onSelect = { onSaveSettings(settings.copy(posterWidthDp = it)) }
                            )
                            NuvioSettingsDivider(hasIcon = false)
                            NuvioChipGroupRow(
                                title = "Corner Radius",
                                description = "Adjust corner rounding of poster cards",
                                items = listOf(4, 10, 14, 18, 24),
                                selected = settings.posterCornerRadiusDp,
                                labelOf = {
                                    when (it) {
                                        4 -> "Sharp (4dp)"
                                        10 -> "Subtle (10dp)"
                                        14 -> "Rounded (14dp)"
                                        18 -> "Classic (18dp)"
                                        else -> "Pill (24dp)"
                                    }
                                },
                                onSelect = { onSaveSettings(settings.copy(posterCornerRadiusDp = it)) }
                            )
                            NuvioSettingsDivider(hasIcon = false)
                            NuvioSwitchRow(
                                title = "Hide labels",
                                description = "Hide title & year captions below poster cards",
                                checked = settings.hideCardLabels,
                                onCheckedChange = { onSaveSettings(settings.copy(hideCardLabels = it)) }
                            )
                        }
                    }
                }

                item {
                    NuvioSettingsSection(title = "LIVE PREVIEW") {
                        NuvioSettingsGroup {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val aspect = if (settings.cardStyle == CardStyle.LANDSCAPE) 16f / 9f else 2f / 3f
                                val w = if (settings.cardStyle == CardStyle.LANDSCAPE) (settings.posterWidthDp * 1.45f).dp else settings.posterWidthDp.dp
                                Column(
                                    modifier = Modifier.width(w),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(aspect)
                                            .clip(RoundedCornerShape(settings.posterCornerRadiusDp.dp))
                                            .background(accent.copy(alpha = 0.22f))
                                            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(settings.posterCornerRadiusDp.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White)
                                    }
                                    if (!settings.hideCardLabels) {
                                        Text("Sample Title", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color.White, maxLines = 1)
                                        Text("2026", fontSize = 10.sp, color = NuvioTextSecondary)
                                    }
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("Width: ${settings.posterWidthDp}dp", fontSize = 13.sp, color = Color.White)
                                    Text("Corner radius: ${settings.posterCornerRadiusDp}dp", fontSize = 13.sp, color = NuvioTextSecondary)
                                    Text(if (settings.hideCardLabels) "Labels hidden" else "Labels visible", fontSize = 12.sp, color = accent)
                                }
                            }
                        }
                    }
                }
            }

            // =========================================================================
            // STREAMS PAGE
            // =========================================================================
            if (page == SettingsPage.STREAMS) {
                item {
                    NuvioSettingsSection(title = "DISPLAY") {
                        NuvioSettingsGroup {
                            NuvioSwitchRow(
                                title = "Show File Size Badges",
                                description = "Display parsed file size badges on stream cards",
                                checked = settings.showFileSizeBadges,
                                onCheckedChange = { onSaveSettings(settings.copy(showFileSizeBadges = it)) }
                            )
                            NuvioSettingsDivider(hasIcon = false)
                            NuvioSwitchRow(
                                title = "Smart Stream Sorting",
                                description = "Prioritize direct/cached instant sources, hardware codecs & reliable addons",
                                checked = settings.autoSortStreamsByQuality,
                                onCheckedChange = { onSaveSettings(settings.copy(autoSortStreamsByQuality = it)) }
                            )
                            NuvioSettingsDivider(hasIcon = false)
                            NuvioChipGroupRow(
                                title = "Preferred Quality Cap",
                                description = "Prefer or cap streams above selected resolution",
                                items = listOf(0, 2160, 1080, 720),
                                selected = settings.maxStreamQualityCap,
                                labelOf = { if (it == 0) "Unlimited" else "${it}p" },
                                onSelect = { onSaveSettings(settings.copy(maxStreamQualityCap = it)) }
                            )
                            NuvioSettingsDivider(hasIcon = false)
                            NuvioChipGroupRow(
                                title = "Preferred Stream Language",
                                description = "Boost matching language links first in stream results",
                                items = StreamLang.entries,
                                selected = StreamLang.of(settings.preferredStreamLangCode),
                                labelOf = { it.label },
                                onSelect = { onSaveSettings(settings.copy(preferredStreamLangCode = it.code)) }
                            )
                        }
                    }
                }
            }

            // =========================================================================
            // DETAIL PAGE (META SCREEN)
            // =========================================================================
            if (page == SettingsPage.META_SCREEN) {
                item {
                    NuvioSettingsSection(title = "SECTIONS") {
                        NuvioSettingsGroup {
                            NuvioSwitchRow(
                                title = "Cast",
                                description = "Principal cast list.",
                                checked = settings.showCastRow,
                                onCheckedChange = { onSaveSettings(settings.copy(showCastRow = it)) }
                            )
                            NuvioSettingsDivider(hasIcon = false)
                            NuvioSwitchRow(
                                title = "More like this",
                                description = "TMDB recommendation backdrops on detail page",
                                checked = settings.showMoreLikeThis,
                                onCheckedChange = { onSaveSettings(settings.copy(showMoreLikeThis = it)) }
                            )
                            NuvioSettingsDivider(hasIcon = false)
                            NuvioSwitchRow(
                                title = "Blur Unwatched Episodes",
                                description = "Blur episode thumbnails until watched to avoid spoilers.",
                                checked = settings.blurUnwatchedEpisodes,
                                onCheckedChange = { onSaveSettings(settings.copy(blurUnwatchedEpisodes = it)) }
                            )
                        }
                    }
                }
            }

            // =========================================================================
            // CONTENT & DISCOVERY PAGE (Word-for-word Nuvio)
            // =========================================================================
            if (page == SettingsPage.CONTENT_DISCOVERY) {
                item {
                    NuvioSettingsSection(title = "SEARCH") {
                        NuvioSettingsGroup {
                            NuvioSwitchRow(
                                title = "Recent Searches",
                                description = "Save recent searches and show them when the search bar is focused.",
                                checked = settings.recentSearchesEnabled,
                                onCheckedChange = { onSaveSettings(settings.copy(recentSearchesEnabled = it)) }
                            )
                        }
                    }
                }

                item {
                    NuvioSettingsSection(title = "SOURCES") {
                        NuvioSettingsGroup {
                            NuvioNavigationRow(
                                title = "Addons",
                                description = "Install, remove, refresh, and sort Stremio HTTP addons.",
                                onClick = onOpenAddons
                            )
                            NuvioSettingsDivider(hasIcon = false)
                            NuvioNavigationRow(
                                title = "Plugins",
                                description = "Install JavaScript scraper repositories separately.",
                                onClick = onOpenPlugins
                            )
                            NuvioSettingsDivider(hasIcon = false)
                            NuvioNavigationRow(
                                title = "CloudStream",
                                description = "Install CloudStream (.cs3) repositories & toggle plugins separately.",
                                onClick = onOpenCloudStream
                            )
                            NuvioSettingsDivider(hasIcon = false)
                            NuvioNavigationRow(
                                title = "Reset Addon Reliability History",
                                description = "Clear recorded failure cooldowns across all source providers",
                                onClick = onResetSourceHealth
                            )
                        }
                    }
                }

                item {
                    NuvioSettingsSection(title = "HOME") {
                        NuvioSettingsGroup {
                            NuvioNavigationRow(
                                title = "Catalogs",
                                description = "Choose, rename, and reorder the catalogs and collections shown on Home.",
                                onClick = { page = SettingsPage.CATALOGS }
                            )
                            NuvioSettingsDivider(hasIcon = false)
                            NuvioSwitchRow(
                                title = "Public Domain & Archive Cinema",
                                description = "Include free classic & public-domain streams",
                                checked = settings.showArchiveFreeFilms,
                                onCheckedChange = { onSaveSettings(settings.copy(showArchiveFreeFilms = it)) }
                            )
                            NuvioSettingsDivider(hasIcon = false)
                            NuvioSwitchRow(
                                title = "Kids-Safe Content Filter",
                                description = "Restrict catalogs and streams to family-safe titles",
                                checked = settings.kidsSafeFilter,
                                onCheckedChange = { onSaveSettings(settings.copy(kidsSafeFilter = it)) }
                            )
                            NuvioSettingsDivider(hasIcon = false)
                            NuvioSwitchRow(
                                title = "Include Adult Content",
                                description = "Allow 18+ results from compatible catalogs",
                                checked = settings.includeAdultContent,
                                onCheckedChange = { onSaveSettings(settings.copy(includeAdultContent = it)) }
                            )
                        }
                    }
                }
            }

            // =========================================================================
            // CATALOGS MANAGEMENT PAGE
            // =========================================================================
            if (page == SettingsPage.CATALOGS) {
                item {
                    NuvioSettingsSection(
                        title = "HOME CATALOG ROWS",
                        actionLabel = "Reset",
                        onActionClick = onResetCatalogs
                    ) {
                        if (catalogConfigs.isEmpty()) {
                            NuvioSettingsGroup {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text("No catalog rows loaded yet", color = Color.White, fontWeight = FontWeight.SemiBold)
                                    Text("Tap Refresh to sync catalog rows from your enabled addons.", fontSize = 13.sp, color = NuvioTextSecondary)
                                    Button(onClick = onRefreshCatalogs) { Text("Refresh Catalogs") }
                                }
                            }
                        } else {
                            NuvioSettingsGroup {
                                catalogConfigs.forEachIndexed { idx, row ->
                                    if (idx > 0) NuvioSettingsDivider(hasIcon = false)
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = row.displayTitle,
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (row.enabled) Color.White else NuvioTextSecondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${row.sourceLabel} • ${if (row.enabled) "Visible" else "Hidden"} • ${row.placement.label}",
                                                    fontSize = 12.sp,
                                                    color = NuvioTextSecondary
                                                )
                                            }
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                IconButton(onClick = { onToggleCatalogHeroSource(row.id) }, modifier = Modifier.size(34.dp)) {
                                                    Icon(
                                                        if (row.heroSourceEnabled) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                                        contentDescription = "Hero source",
                                                        tint = if (row.heroSourceEnabled) Color(0xFFF5C518) else NuvioTextSecondary,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                                IconButton(onClick = { onToggleCatalogEnabled(row.id) }, modifier = Modifier.size(34.dp)) {
                                                    Icon(
                                                        if (row.enabled) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                                        contentDescription = "Toggle visibility",
                                                        tint = if (row.enabled) accent else NuvioTextSecondary,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            FilterChip(
                                                selected = row.placement != RowPlacement.DEFAULT,
                                                onClick = {
                                                    val next = when (row.placement) {
                                                        RowPlacement.DEFAULT -> RowPlacement.PIN_TOP
                                                        RowPlacement.PIN_TOP -> RowPlacement.PIN_BOTTOM
                                                        RowPlacement.PIN_BOTTOM -> RowPlacement.DEFAULT
                                                    }
                                                    onSetCatalogPlacement(row.id, next)
                                                },
                                                leadingIcon = { Icon(Icons.Rounded.PushPin, contentDescription = null, modifier = Modifier.size(14.dp)) },
                                                label = { Text(row.placement.label, fontSize = 11.sp) }
                                            )
                                            OutlinedButton(
                                                onClick = { renamingRow = row },
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                                modifier = Modifier.height(32.dp)
                                            ) {
                                                Text("Rename", fontSize = 11.sp)
                                            }
                                            Spacer(Modifier.weight(1f))
                                            IconButton(onClick = { onMoveCatalog(row.id, -1) }, enabled = idx > 0, modifier = Modifier.size(32.dp)) {
                                                Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Move Up", modifier = Modifier.size(18.dp))
                                            }
                                            IconButton(onClick = { onMoveCatalog(row.id, 1) }, enabled = idx < catalogConfigs.lastIndex, modifier = Modifier.size(32.dp)) {
                                                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Move Down", modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // =========================================================================
            // PLAYBACK PAGE (Exact Nuvio Subsections)
            // =========================================================================
            if (page == SettingsPage.PLAYBACK) {
                item {
                    NuvioSettingsSection(title = "PLAYER") {
                        NuvioSettingsGroup {
                            NuvioChipGroupRow(
                                title = "Player",
                                description = "Choose which player handles new playback.",
                                items = listOf(false to "Internal", true to "External"),
                                selected = settings.useExternalPlayer to (if (settings.useExternalPlayer) "External" else "Internal"),
                                labelOf = { it.second },
                                onSelect = { onSaveSettings(settings.copy(useExternalPlayer = it.first)) }
                            )
                            if (settings.useExternalPlayer) {
                                val players = remember { ExternalPlayer.installed(context) }
                                NuvioSettingsDivider(hasIcon = false)
                                NuvioChipGroupRow(
                                    title = "External Player App",
                                    description = "Open playback with system chooser or selected app",
                                    items = listOf("" to "System Chooser") + players.map { it.packageName to it.label },
                                    selected = (settings.externalPlayerPackage to (players.firstOrNull { it.packageName == settings.externalPlayerPackage }?.label ?: "System Chooser")),
                                    labelOf = { it.second },
                                    onSelect = { onSaveSettings(settings.copy(externalPlayerPackage = it.first)) }
                                )
                            }
                            NuvioSettingsDivider(hasIcon = false)
                            NuvioSwitchRow(
                                title = "Hardware Decoding",
                                description = "Use device hardware video codecs for smooth playback",
                                checked = settings.hardwareAcceleration,
                                onCheckedChange = { onSaveSettings(settings.copy(hardwareAcceleration = it)) }
                            )
                            NuvioSettingsDivider(hasIcon = false)
                            NuvioSwitchRow(
                                title = "Picture-in-Picture",
                                description = "Auto-enter floating PiP window on Home navigation",
                                checked = settings.enablePip,
                                onCheckedChange = { onSaveSettings(settings.copy(enablePip = it)) }
                            )
                            NuvioSettingsDivider(hasIcon = false)
                            NuvioSwitchRow(
                                title = "Minimize to Mini-Player",
                                description = "Keep active stream playable inside floating bar",
                                checked = settings.useMiniPlayer,
                                onCheckedChange = { onSaveSettings(settings.copy(useMiniPlayer = it)) }
                            )
                            NuvioSettingsDivider(hasIcon = false)
                            NuvioChipGroupRow(
                                title = "Resize Mode",
                                description = "Default video aspect mode on startup",
                                items = AspectMode.entries,
                                selected = settings.defaultAspectMode,
                                labelOf = { it.label },
                                onSelect = { onSaveSettings(settings.copy(defaultAspectMode = it)) }
                            )
                            NuvioSettingsDivider(hasIcon = false)
                            NuvioChipGroupRow(
                                title = "Default Playback Speed",
                                description = "Initial speed when opening a video",
                                items = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f),
                                selected = settings.defaultPlaybackSpeed,
                                labelOf = { "${it}x" },
                                onSelect = { onSaveSettings(settings.copy(defaultPlaybackSpeed = it)) }
                            )
                        }
                    }
                }

                item {
                    NuvioSettingsSection(title = "STREAM SELECTION") {
                        NuvioSettingsGroup {
                            NuvioSwitchRow(
                                title = "Reuse Last Link",
                                description = "Prioritize the last working addon & stream format on next episode",
                                checked = settings.reuseLastLinkEnabled,
                                onCheckedChange = { onSaveSettings(settings.copy(reuseLastLinkEnabled = it)) }
                            )
                            NuvioSettingsDivider(hasIcon = false)
                            NuvioSwitchRow(
                                title = "Auto-resolve Best Stream",
                                description = "Probe top stream automatically when pressing Play",
                                checked = settings.autoResolveBestStream,
                                onCheckedChange = { onSaveSettings(settings.copy(autoResolveBestStream = it)) }
                            )
                            NuvioSettingsDivider(hasIcon = false)
                            NuvioSwitchRow(
                                title = "Auto-failover Next Stream",
                                description = "Switch automatically to backup link if playback fails",
                                checked = settings.autoFailoverStream,
                                onCheckedChange = { onSaveSettings(settings.copy(autoFailoverStream = it)) }
                            )
                        }
                    }
                }

                item {
                    NuvioSettingsSection(title = "NEXT EPISODE") {
                        NuvioSettingsGroup {
                            NuvioSwitchRow(
                                title = "Auto-play Next Episode",
                                description = "Start next episode automatically when prompt appears.",
                                checked = settings.autoPlayNextEpisode,
                                onCheckedChange = { onSaveSettings(settings.copy(autoPlayNextEpisode = it)) }
                            )
                            if (settings.autoPlayNextEpisode) {
                                NuvioSettingsDivider(hasIcon = false)
                                NuvioSliderRow(
                                    title = "Up Next Prompt Timing",
                                    value = settings.nextEpisodePromptSeconds.toFloat(),
                                    valueLabel = "${settings.nextEpisodePromptSeconds}s before end",
                                    range = 15f..60f,
                                    onValueChange = { onSaveSettings(settings.copy(nextEpisodePromptSeconds = it.toInt())) }
                                )
                            }
                        }
                    }
                }

                item {
                    NuvioSettingsSection(title = "SKIP SEGMENTS") {
                        NuvioSettingsGroup {
                            NuvioSwitchRow(
                                title = "Auto-Skip Intro & Credits",
                                description = "Automatically skip intro, recap & outro segments when detected",
                                checked = settings.autoSkipIntro,
                                onCheckedChange = { onSaveSettings(settings.copy(autoSkipIntro = it)) }
                            )
                            NuvioSettingsDivider(hasIcon = false)
                            NuvioSliderRow(
                                title = "Fallback Intro Duration",
                                value = settings.introEndSeconds.toFloat(),
                                valueLabel = "${settings.introEndSeconds}s",
                                range = 45f..150f,
                                onValueChange = { onSaveSettings(settings.copy(introEndSeconds = it.toInt())) }
                            )
                        }
                    }
                }

                item {
                    NuvioSettingsSection(title = "PLAYER EXTRAS & GESTURES") {
                        NuvioSettingsGroup {
                            NuvioSwitchRow(
                                title = "Touch Gestures",
                                description = "Allow swipes and double-taps on the player surface to seek, adjust brightness, or adjust volume.",
                                checked = settings.enableDoubleTapSeek,
                                onCheckedChange = { onSaveSettings(settings.copy(enableDoubleTapSeek = it)) }
                            )
                            NuvioSettingsDivider(hasIcon = false)
                            NuvioSwitchRow(
                                title = "Left Swipe Brightness",
                                description = "Slide vertically on left half to control screen brightness",
                                checked = settings.enableBrightnessGesture,
                                onCheckedChange = { onSaveSettings(settings.copy(enableBrightnessGesture = it)) }
                            )
                            NuvioSettingsDivider(hasIcon = false)
                            NuvioSwitchRow(
                                title = "Right Swipe Volume",
                                description = "Slide vertically on right half to control media volume",
                                checked = settings.enableVolumeGesture,
                                onCheckedChange = { onSaveSettings(settings.copy(enableVolumeGesture = it)) }
                            )
                            NuvioSettingsDivider(hasIcon = false)
                            NuvioSwitchRow(
                                title = "Show End Time Clock",
                                description = "Display projected finish wall-clock time in player HUD",
                                checked = settings.showPlayerClockEndTime,
                                onCheckedChange = { onSaveSettings(settings.copy(showPlayerClockEndTime = it)) }
                            )
                            NuvioSettingsDivider(hasIcon = false)
                            NuvioChipGroupRow(
                                title = "Skip Step Duration",
                                description = "Seconds jumped per double-tap or skip button press",
                                items = listOf(5, 10, 15, 30),
                                selected = settings.seekIntervalSeconds,
                                labelOf = { "${it}s" },
                                onSelect = { onSaveSettings(settings.copy(seekIntervalSeconds = it)) }
                            )
                        }
                    }
                }

                item {
                    NuvioSettingsSection(title = "SUBTITLE AND AUDIO") {
                        NuvioSettingsGroup {
                            NuvioSwitchRow(
                                title = "Night Mode Audio (DRC)",
                                description = "Compress loud explosions & boost clear dialogue at low volume",
                                checked = settings.nightModeAudio,
                                onCheckedChange = { onSaveSettings(settings.copy(nightModeAudio = it)) }
                            )
                            NuvioSettingsDivider(hasIcon = false)
                            NuvioSwitchRow(
                                title = "OpenSubtitles Lookup",
                                description = "Search OpenSubtitles REST API inside the video player",
                                checked = settings.enableOpenSubtitles,
                                onCheckedChange = { onSaveSettings(settings.copy(enableOpenSubtitles = it)) }
                            )
                            NuvioSettingsDivider(hasIcon = false)
                            NuvioSwitchRow(
                                title = "Include Hearing Impaired (HI)",
                                description = "Include SDH / HI subtitle tracks in OpenSubtitles results",
                                checked = settings.openSubtitlesIncludeHi,
                                onCheckedChange = { onSaveSettings(settings.copy(openSubtitlesIncludeHi = it)) }
                            )
                            NuvioSettingsDivider(hasIcon = false)
                            NuvioChipGroupRow(
                                title = "Preferred Audio Language",
                                description = "Default audio track language code",
                                items = listOf("eng", "hin", "spa", "jpn", "kor", "fre"),
                                selected = settings.preferredAudioLang,
                                labelOf = { it.uppercase() },
                                onSelect = { onSaveSettings(settings.copy(preferredAudioLang = it)) }
                            )
                            NuvioSettingsDivider(hasIcon = false)
                            NuvioChipGroupRow(
                                title = "Preferred Subtitle Language",
                                description = "Default subtitle track language code",
                                items = listOf("eng", "hin", "spa", "jpn", "kor", "off"),
                                selected = settings.preferredSubtitleLang,
                                labelOf = { it.uppercase() },
                                onSelect = { onSaveSettings(settings.copy(preferredSubtitleLang = it)) }
                            )
                            NuvioSettingsDivider(hasIcon = false)
                            NuvioSliderRow(
                                title = "Subtitle Font Size",
                                value = settings.subtitleFontSizeSp,
                                valueLabel = "${settings.subtitleFontSizeSp.toInt()}sp",
                                range = 14f..28f,
                                onValueChange = { onSaveSettings(settings.copy(subtitleFontSizeSp = it)) }
                            )
                            NuvioSettingsDivider(hasIcon = false)
                            NuvioChipGroupRow(
                                title = "Subtitle Text Color",
                                description = "Primary subtitle caption color",
                                items = SubtitleColorPreset.entries,
                                selected = settings.subtitleColorPreset,
                                labelOf = { it.label },
                                onSelect = { onSaveSettings(settings.copy(subtitleColorPreset = it)) }
                            )
                            NuvioSettingsDivider(hasIcon = false)
                            NuvioSliderRow(
                                title = "Subtitle Background Opacity",
                                value = settings.subtitleBgOpacity,
                                valueLabel = "${(settings.subtitleBgOpacity * 100).toInt()}%",
                                range = 0f..0.9f,
                                onValueChange = { onSaveSettings(settings.copy(subtitleBgOpacity = it)) }
                            )
                        }
                    }
                }

                item {
                    NuvioSettingsSection(title = "DECODER & BUFFER") {
                        NuvioSettingsGroup {
                            NuvioChipGroupRow(
                                title = "Buffer Profile",
                                description = "Control ExoPlayer startup & network buffering size",
                                items = BufferPreset.entries,
                                selected = settings.bufferPreset,
                                labelOf = { it.label },
                                onSelect = { onSaveSettings(settings.copy(bufferPreset = it)) }
                            )
                        }
                    }
                }

                item {
                    NuvioSettingsSection(title = "P2P STREAMING") {
                        NuvioSettingsGroup {
                            NuvioSwitchRow(
                                title = "P2P Streaming",
                                description = "Allow peer-to-peer (torrent) streams",
                                checked = settings.allowTorrentStreams,
                                onCheckedChange = { onSaveSettings(settings.copy(allowTorrentStreams = it)) }
                            )
                            NuvioSettingsDivider(hasIcon = false)
                            NuvioSwitchRow(
                                title = "Hide torrent stats",
                                description = "Hide buffer, seeds, peers and download speed during loading and playback",
                                checked = settings.hideTorrentStats,
                                onCheckedChange = { onSaveSettings(settings.copy(hideTorrentStats = it)) }
                            )
                            NuvioSettingsDivider(hasIcon = false)
                            NuvioChipGroupRow(
                                title = "Torrent profile",
                                description = "Balance peer connections, battery & startup speed",
                                items = listOf("Soft", "Balanced", "Fast"),
                                selected = settings.torrentProfile,
                                labelOf = { it },
                                onSelect = { onSaveSettings(settings.copy(torrentProfile = it)) }
                            )
                        }
                    }
                }
            }

            // =========================================================================
            // DOWNLOADS PAGE
            // =========================================================================
            if (page == SettingsPage.DOWNLOADS) {
                item {
                    NuvioSettingsSection(title = "DOWNLOADS") {
                        NuvioSettingsGroup {
                            NuvioNavigationRow(
                                title = "Download Location",
                                description = "Internal Storage (Private)",
                                icon = Icons.Rounded.Download,
                                onClick = onOpenLibrary
                            )
                            NuvioSettingsDivider()
                            NuvioSwitchRow(
                                title = "Wi-Fi Only Downloads",
                                description = "Pause offline downloads on metered cellular networks",
                                checked = settings.downloadWifiOnly,
                                onCheckedChange = { onSaveSettings(settings.copy(downloadWifiOnly = it)) }
                            )
                            NuvioSettingsDivider(hasIcon = false)
                            NuvioNavigationRow(
                                title = "Open Downloaded Titles",
                                description = "Play or manage saved offline movies & episodes",
                                onClick = onOpenLibrary
                            )
                        }
                    }
                }
            }

            // =========================================================================
            // INTEGRATIONS PAGE
            // =========================================================================
            if (page == SettingsPage.INTEGRATIONS) {
                item {
                    NuvioSettingsSection(title = "INTEGRATIONS") {
                        NuvioSettingsGroup {
                            NuvioSwitchRow(
                                title = "TMDB Enrichment",
                                description = "Rich backdrops, cast profiles, trailers & recommendations",
                                checked = settings.tmdbAutoEnrich,
                                onCheckedChange = { onSaveSettings(settings.copy(tmdbAutoEnrich = it)) }
                            )
                            NuvioSettingsDivider(hasIcon = false)
                            NuvioNavigationRow(
                                title = "API Keys (TMDB, OMDb, MDBList, Trakt, Simkl)",
                                description = "Configure personal API credentials for enrichment & ratings",
                                icon = Icons.Rounded.Key,
                                onClick = { showKeysDialog = true }
                            )
                        }
                    }
                }
            }

            // =========================================================================
            // TRACKING PAGE
            // =========================================================================
            if (page == SettingsPage.TRACKING) {
                item {
                    NuvioSettingsSection(title = "TRAKT & SIMKL") {
                        NuvioSettingsGroup {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Rounded.CloudSync, contentDescription = null, tint = accent)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Trakt.tv Account", fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = Color.White)
                                        Text(
                                            text = if (settings.traktSyncEnabled) {
                                                "Connected${if (settings.traktUsername.isNotBlank()) " (@${settings.traktUsername})" else ""}"
                                            } else traktAuthStatus ?: "Not connected",
                                            fontSize = 12.sp,
                                            color = NuvioTextSecondary
                                        )
                                    }
                                }

                                if (traktDeviceCode != null) {
                                    Surface(
                                        color = NuvioSurfaceElevated,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(0.75.dp, accent.copy(alpha = 0.45f))
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text("Activation Code: ${traktDeviceCode.userCode}", fontWeight = FontWeight.Bold, color = Color.White)
                                            Text("Visit ${traktDeviceCode.verificationUrl} and enter the code above.", fontSize = 12.sp, color = NuvioTextSecondary)
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                OutlinedButton(
                                                    onClick = {
                                                        clipboard.setText(AnnotatedString(traktDeviceCode.userCode))
                                                        runCatching {
                                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(traktDeviceCode.verificationUrl)))
                                                        }
                                                    }
                                                ) { Text("Copy & Open") }
                                                Button(onClick = onVerifyTraktPairing) { Text("Verify") }
                                            }
                                        }
                                    }
                                } else {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (settings.traktSyncEnabled) {
                                            OutlinedButton(onClick = onDisconnectTrakt) { Text("Disconnect") }
                                        } else {
                                            Button(onClick = onStartTraktPairing) { Text("Connect Trakt") }
                                        }
                                        OutlinedButton(onClick = { showKeysDialog = true }) { Text("Client Keys") }
                                    }
                                }
                            }
                            NuvioSettingsDivider(hasIcon = false)
                            NuvioSwitchRow(
                                title = "Auto-scrobble Playback",
                                description = "Automatically sync watch progress & history to connected trackers",
                                checked = settings.autoScrobble,
                                onCheckedChange = { onSaveSettings(settings.copy(autoScrobble = it)) }
                            )
                            NuvioSettingsDivider(hasIcon = false)
                            NuvioSwitchRow(
                                title = "Simkl Sync",
                                description = "Enable Simkl tracking integration using configured Simkl Client ID",
                                checked = settings.simklSyncEnabled,
                                onCheckedChange = { onSaveSettings(settings.copy(simklSyncEnabled = it)) }
                            )
                        }
                    }
                }
            }

            // =========================================================================
            // NOTIFICATIONS PAGE (Word-for-word Nuvio)
            // =========================================================================
            if (page == SettingsPage.NOTIFICATIONS) {
                item {
                    NuvioSettingsSection(title = "ALERTS") {
                        NuvioSettingsGroup {
                            NuvioSwitchRow(
                                title = "Episode release alerts",
                                description = "Schedule local notifications when a new episode for a saved show becomes available.",
                                checked = settings.episodeReleaseAlertsEnabled,
                                onCheckedChange = { onSaveSettings(settings.copy(episodeReleaseAlertsEnabled = it)) }
                            )
                        }
                    }
                }
                item {
                    NuvioSettingsSection(title = "TEST") {
                        NuvioSettingsGroup {
                            NuvioNavigationRow(
                                title = "Send Test Notification",
                                description = if (settings.episodeReleaseAlertsEnabled) {
                                    "Send a local test episode alert notification."
                                } else "Enable episode release alerts above to send a test notification.",
                                icon = Icons.Rounded.Notifications,
                                onClick = { onSendTestNotification(context) }
                            )
                        }
                    }
                }
            }

            // =========================================================================
            // ADVANCED PAGE (Word-for-word Nuvio)
            // =========================================================================
            if (page == SettingsPage.ADVANCED) {
                item {
                    NuvioSettingsSection(title = "STARTUP") {
                        NuvioSettingsGroup {
                            NuvioSwitchRow(
                                title = "Remember Last Profile",
                                description = "Open the last selected profile at startup. A locked profile still asks for its PIN.",
                                checked = settings.rememberLastProfile,
                                onCheckedChange = { onSaveSettings(settings.copy(rememberLastProfile = it)) }
                            )
                        }
                    }
                }

                item {
                    NuvioSettingsSection(title = "BACKUP & RESTORE") {
                        NuvioSettingsGroup {
                            NuvioNavigationRow(
                                title = "Export Backup JSON",
                                description = "Generate full configuration, addons, profiles & library JSON",
                                icon = Icons.Rounded.Backup,
                                onClick = onExportBackup
                            )
                            NuvioSettingsDivider()
                            NuvioNavigationRow(
                                title = "Import Backup JSON",
                                description = "Restore settings & addons from pasted backup JSON",
                                icon = Icons.Rounded.Restore,
                                onClick = { showImportDialog = true }
                            )
                        }
                    }
                }

                item {
                    NuvioSettingsSection(title = "CACHE") {
                        NuvioSettingsGroup {
                            NuvioNavigationRow(
                                title = "Clear Continue Watching Cache",
                                description = "Remove cached Continue Watching data and refresh watch progress",
                                icon = Icons.Rounded.CleaningServices,
                                onClick = onClearContinueWatchingCache
                            )
                            NuvioSettingsDivider()
                            NuvioNavigationRow(
                                title = "Clear Metadata Cache",
                                description = "Remove cached posters, genres and artwork, then fetch them again",
                                icon = Icons.Rounded.DeleteSweep,
                                onClick = { onClearMetadataCache(context) }
                            )
                            NuvioSettingsDivider()
                            NuvioNavigationRow(
                                title = "Reset All Settings",
                                description = "Restore default appearance & playback settings",
                                icon = Icons.Rounded.RestartAlt,
                                onClick = { showResetConfirm = true }
                            )
                        }
                    }
                }

                item {
                    NuvioSettingsSection(title = "DEBUGGING") {
                        NuvioSettingsGroup {
                            NuvioNavigationRow(
                                title = "Debug Logs",
                                description = "View, copy, or clear in-app debug logs",
                                icon = Icons.Rounded.BugReport,
                                onClick = { page = SettingsPage.DEBUG_LOGS }
                            )
                        }
                    }
                }
            }

            // =========================================================================
            // DEBUG LOGS PAGE
            // =========================================================================
            if (page == SettingsPage.DEBUG_LOGS) {
                item {
                    val logs = remember(debugRefreshTick) {
                        val base = CrashGuard.getLogs().toMutableList()
                        CrashGuard.lastError?.let { base.add(0, "[LAST CRASH]\n$it") }
                        base
                    }
                    NuvioSettingsSection(title = "ACTIONS") {
                        NuvioSettingsGroup {
                            NuvioNavigationRow(
                                title = "Copy Logs to Clipboard",
                                description = "Copy ${logs.size} in-app log entries",
                                icon = Icons.Rounded.ContentCopy,
                                onClick = {
                                    clipboard.setText(AnnotatedString(logs.joinToString("\n").ifBlank { "No logs captured yet." }))
                                }
                            )
                            NuvioSettingsDivider()
                            NuvioNavigationRow(
                                title = "Clear Logs",
                                description = "Clear the in-memory debug log buffer",
                                icon = Icons.Rounded.DeleteSweep,
                                onClick = {
                                    CrashGuard.clearLogs()
                                    debugRefreshTick++
                                }
                            )
                        }
                    }
                }
                item {
                    val logs = remember(debugRefreshTick) {
                        val base = CrashGuard.getLogs().toMutableList()
                        CrashGuard.lastError?.let { base.add(0, "[LAST CRASH]\n$it") }
                        base
                    }
                    NuvioSettingsSection(title = "RECENT LOGS") {
                        NuvioSettingsGroup {
                            if (logs.isEmpty()) {
                                Box(Modifier.fillMaxWidth().padding(20.dp)) {
                                    Text("No logs captured yet.", color = NuvioTextSecondary, fontSize = 13.sp)
                                }
                            } else {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    logs.take(50).forEach { line ->
                                        Text(line, fontSize = 11.sp, color = Color(0xFFD0D3DF))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // =========================================================================
            // ABOUT PAGE (Brand emblem only here, no redundant version spam)
            // =========================================================================
            if (page == SettingsPage.ABOUT) {
                item {
                    NuvioSettingsGroup {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Image(
                                    painter = painterResource(R.drawable.ic_zuuvio_logo),
                                    contentDescription = "Zuuvio",
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                                Column {
                                    Text("Zuuvio", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                    Text("Media Companion & Player", fontSize = 12.sp, color = NuvioTextSecondary)
                                }
                            }
                            Text(
                                text = "Multi-source media companion and player supporting Stremio addons, CloudStream .cs3 plugins, JS scrapers in QuickJS, P2P torrent streaming, OpenSubtitles REST lookup, and skip segments. It does not host or distribute media content.",
                                fontSize = 13.sp,
                                lineHeight = 19.sp,
                                color = NuvioTextSecondary
                            )
                        }
                    }
                }
                item {
                    NuvioSettingsSection(title = "ABOUT") {
                        NuvioSettingsGroup {
                            NuvioNavigationRow(
                                title = "Licenses & Attribution",
                                description = "Data sources, acknowledgements, and platform licenses",
                                icon = Icons.Rounded.Policy,
                                onClick = { page = SettingsPage.LICENSES }
                            )
                        }
                    }
                }
            }

            // =========================================================================
            // LICENSES & ATTRIBUTION PAGE
            // =========================================================================
            if (page == SettingsPage.LICENSES) {
                item {
                    NuvioSettingsSection(title = "OPEN SOURCE & DATA") {
                        NuvioSettingsGroup {
                            LicenseAttributionRow("AndroidX Media3 ExoPlayer", "Used for high-performance hardware video, HLS, and DASH playback.")
                            NuvioSettingsDivider(hasIcon = false)
                            LicenseAttributionRow("Coil & OkHttp", "Used for asynchronous image loading and resilient HTTP networking.")
                            NuvioSettingsDivider(hasIcon = false)
                            LicenseAttributionRow("Haze (Chris Banes)", "Used for GPU translucent glass blur effects. Apache License 2.0.")
                            NuvioSettingsDivider(hasIcon = false)
                            LicenseAttributionRow("The Movie Database (TMDB)", "Used for artwork, cast, trailers, and recommendations. Not endorsed by TMDB.")
                        }
                    }
                }
            }

            // =========================================================================
            // ENHANCED PAGE (Nuvio Enhanced Controls + Diagnostics)
            // =========================================================================
            if (page == SettingsPage.ENHANCED) {
                item(key = "enhanced_tabs") {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("All", "Home", "Player", "System").forEach { tab ->
                            val selected = enhancedCategory == tab
                            FilterChip(
                                selected = selected,
                                onClick = { enhancedCategory = tab },
                                shape = CircleShape,
                                label = {
                                    Text(
                                        text = tab,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = accent,
                                    selectedLabelColor = Color.Black
                                )
                            )
                        }
                    }
                }

                if (enhancedCategory == "All" || enhancedCategory == "Home") {
                    item(key = "enhanced_home") {
                        NuvioSettingsSection(title = "HOME & DETAILS INTELLIGENCE") {
                            NuvioSettingsGroup {
                                NuvioSwitchRow(
                                    title = "Smart Shelf Composer",
                                    description = "Curate an editorial 'Picked For You' shelf from your watchlist and history.",
                                    checked = settings.smartShelvesEnabled,
                                    onCheckedChange = { onSaveSettings(settings.copy(smartShelvesEnabled = it)) }
                                )
                                NuvioSettingsDivider(hasIcon = false)
                                NuvioSwitchRow(
                                    title = "Quiet Home Mode",
                                    description = "Keep the Home feed calm by hiding promotional release badges.",
                                    checked = settings.quietHomeMode,
                                    onCheckedChange = { onSaveSettings(settings.copy(quietHomeMode = it)) }
                                )
                                NuvioSettingsDivider(hasIcon = false)
                                NuvioSwitchRow(
                                    title = "Continue Watching 'Ready' Badge",
                                    description = "Display a quick-resume 'Ready' pill on Continue Watching cards.",
                                    checked = settings.showCwReadyBadge,
                                    onCheckedChange = { onSaveSettings(settings.copy(showCwReadyBadge = it)) }
                                )
                                NuvioSettingsDivider(hasIcon = false)
                                NuvioSwitchRow(
                                    title = "Hero Artwork: Prefer Backdrop",
                                    description = "Show landscape backdrops instead of vertical posters in Hero spotlight.",
                                    checked = settings.heroArtworkBackdrop,
                                    onCheckedChange = { onSaveSettings(settings.copy(heroArtworkBackdrop = it)) }
                                )
                                NuvioSettingsDivider(hasIcon = false)
                                NuvioSwitchRow(
                                    title = "Compact Hero Metadata",
                                    description = "Show concise single-line metadata without long plot text in Hero banner.",
                                    checked = settings.heroCompactMetadata,
                                    onCheckedChange = { onSaveSettings(settings.copy(heroCompactMetadata = it)) }
                                )
                                NuvioSettingsDivider(hasIcon = false)
                                NuvioSwitchRow(
                                    title = "Hero Details Button",
                                    description = "Show the info/details icon button next to Play in Hero spotlight.",
                                    checked = settings.showHeroDetailsButton,
                                    onCheckedChange = { onSaveSettings(settings.copy(showHeroDetailsButton = it)) }
                                )
                                NuvioSettingsDivider(hasIcon = false)
                                NuvioSwitchRow(
                                    title = "Compact Episode Grid by Default",
                                    description = "Default TV series details to compact numbered episode tiles.",
                                    checked = settings.episodeCardsCompact,
                                    onCheckedChange = { onSaveSettings(settings.copy(episodeCardsCompact = it)) }
                                )
                            }
                        }
                    }
                }

                if (enhancedCategory == "All" || enhancedCategory == "Player") {
                    item(key = "enhanced_player") {
                        NuvioSettingsSection(title = "PLAYER HUD & AUDIO BOOST") {
                            NuvioSettingsGroup {
                                NuvioSwitchRow(
                                    title = "Volume Boost (Up to 200%)",
                                    description = "Boost quiet streams beyond 100% using Android LoudnessEnhancer.",
                                    checked = settings.volumeBoostEnabled,
                                    onCheckedChange = { onSaveSettings(settings.copy(volumeBoostEnabled = it)) }
                                )
                                NuvioSettingsDivider(hasIcon = false)
                                NuvioSwitchRow(
                                    title = "Player Status Overlay",
                                    description = "Show playback buffer / active link status chip inside player controls.",
                                    checked = settings.showPlayerStatusOverlay,
                                    onCheckedChange = { onSaveSettings(settings.copy(showPlayerStatusOverlay = it)) }
                                )
                                NuvioSettingsDivider(hasIcon = false)
                                NuvioSwitchRow(
                                    title = "Next Episode Button",
                                    description = "Show a quick Next Episode skip control during series playback.",
                                    checked = settings.showNextEpisodeButton,
                                    onCheckedChange = { onSaveSettings(settings.copy(showNextEpisodeButton = it)) }
                                )
                                NuvioSettingsDivider(hasIcon = false)
                                NuvioSwitchRow(
                                    title = "Hide Torrent Peer Stats",
                                    description = "Keep torrent speed and seeders pill hidden inside the player overlay.",
                                    checked = settings.hideTorrentStats,
                                    onCheckedChange = { onSaveSettings(settings.copy(hideTorrentStats = it)) }
                                )
                                NuvioSettingsDivider(hasIcon = false)
                                NuvioSwitchRow(
                                    title = "Hide Lock Screen Button",
                                    description = "Remove lock-controls toggle from the player HUD.",
                                    checked = settings.hidePlayerLockButton,
                                    onCheckedChange = { onSaveSettings(settings.copy(hidePlayerLockButton = it)) }
                                )
                                NuvioSettingsDivider(hasIcon = false)
                                NuvioSwitchRow(
                                    title = "Hide Picture-in-Picture Button",
                                    description = "Remove PiP trigger from the player HUD.",
                                    checked = settings.hidePlayerPipButton,
                                    onCheckedChange = { onSaveSettings(settings.copy(hidePlayerPipButton = it)) }
                                )
                                NuvioSettingsDivider(hasIcon = false)
                                NuvioSwitchRow(
                                    title = "Hide External Player Button",
                                    description = "Remove Open External Player trigger from the player HUD.",
                                    checked = settings.hidePlayerExternalButton,
                                    onCheckedChange = { onSaveSettings(settings.copy(hidePlayerExternalButton = it)) }
                                )
                                NuvioSettingsDivider(hasIcon = false)
                                NuvioSwitchRow(
                                    title = "Hide Resize Mode Button",
                                    description = "Remove Fit / Fill / Zoom button from the player HUD.",
                                    checked = settings.hidePlayerResizeButton,
                                    onCheckedChange = { onSaveSettings(settings.copy(hidePlayerResizeButton = it)) }
                                )
                                NuvioSettingsDivider(hasIcon = false)
                                NuvioSwitchRow(
                                    title = "Hide Playback Speed Button",
                                    description = "Remove speed selector pill from the player HUD.",
                                    checked = settings.hidePlayerSpeedButton,
                                    onCheckedChange = { onSaveSettings(settings.copy(hidePlayerSpeedButton = it)) }
                                )
                            }
                        }
                    }
                }

                if (enhancedCategory == "All" || enhancedCategory == "System") {
                    item(key = "enhanced_system") {
                        NuvioSettingsSection(title = "STREAMS, SYSTEM & DIAGNOSTICS") {
                            NuvioSettingsGroup {
                                NuvioSwitchRow(
                                    title = "Background Stream Prefetch",
                                    description = "Pre-warm addon, CloudStream & JS streams automatically on opening details.",
                                    checked = settings.backgroundStreamPrefetchEnabled,
                                    onCheckedChange = { onSaveSettings(settings.copy(backgroundStreamPrefetchEnabled = it)) }
                                )
                                NuvioSettingsDivider(hasIcon = false)
                                NuvioSwitchRow(
                                    title = "Show System Status Bar",
                                    description = "Keep clock & battery bar visible outside full-screen player.",
                                    checked = settings.statusBarVisible,
                                    onCheckedChange = { onSaveSettings(settings.copy(statusBarVisible = it)) }
                                )
                                NuvioSettingsDivider(hasIcon = false)
                                NuvioNavigationRow(
                                    title = "Pinned Stream Sources (${settings.pinnedStreamAddons.size})",
                                    description = if (settings.pinnedStreamAddons.isEmpty()) {
                                        "Long-press any source pill on Streams screen to pin it first"
                                    } else {
                                        "${settings.pinnedStreamAddons.joinToString(", ")} · Tap to clear all pins"
                                    },
                                    icon = Icons.Rounded.PushPin,
                                    onClick = {
                                        if (settings.pinnedStreamAddons.isNotEmpty()) {
                                            onSaveSettings(settings.copy(pinnedStreamAddons = emptySet()))
                                        }
                                    }
                                )
                                NuvioSettingsDivider()
                                NuvioNavigationRow(
                                    title = "Copy Current Diagnostics",
                                    description = "Copy Android ABI, profile, addons, disabled CS3 & Enhanced snapshot",
                                    icon = Icons.Rounded.ContentCopy,
                                    onClick = {
                                        val diag = buildString {
                                            appendLine("Zuuvio Diagnostics")
                                            appendLine("Android: ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})")
                                            appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL}")
                                            appendLine("ABIs: ${Build.SUPPORTED_ABIS.joinToString(", ")}")
                                            appendLine("Profile: ${activeProfile.name} (kids=${activeProfile.isKids})")
                                            appendLine("Active Sources: $addonsCount")
                                            appendLine("Disabled CS3 Plugins: ${settings.disabledCsPluginIds.size}")
                                            appendLine("Pinned Stream Addons: ${settings.pinnedStreamAddons.joinToString()}")
                                            appendLine("Prefetch: ${settings.backgroundStreamPrefetchEnabled}, VolumeBoost: ${settings.volumeBoostEnabled}")
                                        }
                                        clipboard.setText(AnnotatedString(diag))
                                    }
                                )
                                NuvioSettingsDivider()
                                NuvioNavigationRow(
                                    title = "Copy Last Crash Report",
                                    description = CrashGuard.lastError?.lineSequence()?.firstOrNull()?.take(70)
                                        ?: "No crash recorded in current session · Tap to copy recent logs",
                                    icon = Icons.Rounded.BugReport,
                                    onClick = {
                                        val report = buildString {
                                            appendLine("=== LAST ERROR ===")
                                            appendLine(CrashGuard.lastError ?: "None")
                                            appendLine("\n=== RECENT LOGS ===")
                                            appendLine(CrashGuard.getLogs().takeLast(60).joinToString("\n").ifBlank { "Empty" })
                                        }
                                        clipboard.setText(AnnotatedString(report))
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // API Keys Dialog (TMDB, OMDb, MDBList, Trakt, Simkl)
    if (showKeysDialog) {
        var tmdbKey by remember(settings.tmdbApiKey) { mutableStateOf(settings.tmdbApiKey) }
        var omdbKey by remember(settings.omdbApiKey) { mutableStateOf(settings.omdbApiKey) }
        var mdbKey by remember(settings.mdbListApiKey) { mutableStateOf(settings.mdbListApiKey) }
        var traktId by remember(settings.traktClientId) { mutableStateOf(settings.traktClientId) }
        var traktSecret by remember(settings.traktClientSecret) { mutableStateOf(settings.traktClientSecret) }
        var simklId by remember(settings.simklClientId) { mutableStateOf(settings.simklClientId) }

        AlertDialog(
            onDismissRequest = { showKeysDialog = false },
            title = { Text("API Keys") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = tmdbKey, onValueChange = { tmdbKey = it }, label = { Text("TMDB API Key") }, singleLine = true)
                    OutlinedTextField(value = omdbKey, onValueChange = { omdbKey = it }, label = { Text("OMDb API Key") }, singleLine = true)
                    OutlinedTextField(value = mdbKey, onValueChange = { mdbKey = it }, label = { Text("MDBList API Key") }, singleLine = true)
                    OutlinedTextField(value = traktId, onValueChange = { traktId = it }, label = { Text("Trakt Client ID") }, singleLine = true)
                    OutlinedTextField(value = traktSecret, onValueChange = { traktSecret = it }, label = { Text("Trakt Client Secret") }, singleLine = true)
                    OutlinedTextField(value = simklId, onValueChange = { simklId = it }, label = { Text("Simkl Client ID") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSaveSettings(
                        settings.copy(
                            tmdbApiKey = tmdbKey.trim(),
                            omdbApiKey = omdbKey.trim(),
                            mdbListApiKey = mdbKey.trim(),
                            traktClientId = traktId.trim(),
                            traktClientSecret = traktSecret.trim(),
                            simklClientId = simklId.trim()
                        )
                    )
                    showKeysDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showKeysDialog = false }) { Text("Cancel") } }
        )
    }

    // Custom Accent Hex Dialog
    if (showCustomAccentDialog) {
        var hexInput by remember(settings.customAccentHex) { mutableStateOf(settings.customAccentHex.ifBlank { "F4161A" }) }
        AlertDialog(
            onDismissRequest = { showCustomAccentDialog = false },
            title = { Text("Custom Accent Hex") },
            text = {
                OutlinedTextField(
                    value = hexInput,
                    onValueChange = { hexInput = it.filter { ch -> ch.isDigit() || ch in 'a'..'f' || ch in 'A'..'F' || ch == '#' }.take(7) },
                    label = { Text("#RRGGBB") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    val clean = hexInput.trim().removePrefix("#")
                    if (clean.length == 6 && clean.toLongOrNull(16) != null) {
                        onSaveSettings(settings.copy(customAccentHex = "#$clean"))
                        showCustomAccentDialog = false
                    }
                }) { Text("Apply") }
            },
            dismissButton = { TextButton(onClick = { showCustomAccentDialog = false }) { Text("Cancel") } }
        )
    }

    // Exported Backup JSON Dialog
    if (!exportedBackupJson.isNullOrBlank()) {
        AlertDialog(
            onDismissRequest = onDismissExportedBackup,
            title = { Text("Backup JSON") },
            text = {
                OutlinedTextField(
                    value = exportedBackupJson,
                    onValueChange = {},
                    readOnly = true,
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    clipboard.setText(AnnotatedString(exportedBackupJson))
                    onDismissExportedBackup()
                }) { Text("Copy & Close") }
            },
            dismissButton = { TextButton(onClick = onDismissExportedBackup) { Text("Close") } }
        )
    }

    // Import Backup Dialog
    if (showImportDialog) {
        var jsonInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text("Import Backup JSON") },
            text = {
                OutlinedTextField(
                    value = jsonInput,
                    onValueChange = { jsonInput = it },
                    label = { Text("Paste exported JSON...") },
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (jsonInput.isNotBlank()) {
                        onImportBackup(jsonInput.trim())
                        showImportDialog = false
                    }
                }) { Text("Restore") }
            },
            dismissButton = { TextButton(onClick = { showImportDialog = false }) { Text("Cancel") } }
        )
    }

    // Rename Catalog Dialog
    renamingRow?.let { targetRow ->
        var draft by remember(targetRow.id) { mutableStateOf(targetRow.displayTitle) }
        AlertDialog(
            onDismissRequest = { renamingRow = null },
            title = { Text("Rename Catalog") },
            text = {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    label = { Text(targetRow.originalTitle) },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    onRenameCatalog(targetRow.id, draft)
                    renamingRow = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { renamingRow = null }) { Text("Cancel") } }
        )
    }

    // Reset Settings Confirmation Dialog
    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Reset All Settings?") },
            text = { Text("This restores default theme, playback, and layout preferences.") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        showResetConfirm = false
                        onResetSettings()
                    }
                ) { Text("Reset") }
            },
            dismissButton = { TextButton(onClick = { showResetConfirm = false }) { Text("Cancel") } }
        )
    }
}

// ============================================================================
// Exact Nuvio UI Components (Card, Divider, NavigationRow, GradientSwitch, ChipRow)
// ============================================================================

@Composable
private fun NuvioSettingsSection(
    title: String,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp,
                color = NuvioTextSecondary
            )
            if (actionLabel != null && onActionClick != null) {
                Text(
                    text = actionLabel,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onActionClick)
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }
        content()
    }
}

@Composable
private fun NuvioSettingsGroup(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color(0xFF111116),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.08f))
    ) {
        Column(content = content)
    }
}

@Composable
private fun NuvioSettingsDivider(hasIcon: Boolean = true) {
    HorizontalDivider(
        modifier = Modifier.padding(start = if (hasIcon) 66.dp else 16.dp),
        thickness = 0.75.dp,
        color = Color.White.copy(alpha = 0.07f)
    )
}

@Composable
private fun NuvioNavigationRow(
    title: String,
    description: String? = null,
    icon: ImageVector? = null,
    onClick: () -> Unit
) {
    val accent = MaterialTheme.colorScheme.primary
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Surface(
                modifier = Modifier.size(36.dp),
                color = accent.copy(alpha = 0.14f),
                shape = RoundedCornerShape(10.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
            Spacer(Modifier.width(14.dp))
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White
            )
            if (!description.isNullOrBlank()) {
                Text(
                    text = description,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    color = NuvioTextSecondary
                )
            }
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = NuvioTextSecondary,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun NuvioSwitchRow(
    title: String,
    description: String? = null,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    val accent = MaterialTheme.colorScheme.primary
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 20.dp else 0.dp,
        animationSpec = tween(durationMillis = 180),
        label = "nuvio_switch_thumb"
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .alpha(if (enabled) 1f else 0.5f),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White
            )
            if (!description.isNullOrBlank()) {
                Text(
                    text = description,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    color = NuvioTextSecondary
                )
            }
        }
        // Nuvio Custom Pill Switch
        Box(
            modifier = Modifier
                .size(width = 52.dp, height = 32.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(if (checked) accent else Color(0xFF2B2B36))
                .padding(4.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(
                        if (checked) {
                            if (accent.luminance() > 0.55f) Color.Black else Color.White
                        } else NuvioTextSecondary
                    )
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> NuvioChipGroupRow(
    title: String,
    description: String,
    items: List<T>,
    selected: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit
) {
    val accent = MaterialTheme.colorScheme.primary
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Color.White)
            Text(description, fontSize = 13.sp, lineHeight = 18.sp, color = NuvioTextSecondary)
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items.forEach { entry ->
                val isSel = entry == selected
                FilterChip(
                    selected = isSel,
                    onClick = { onSelect(entry) },
                    label = { Text(labelOf(entry), fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = accent.copy(alpha = 0.22f),
                        selectedLabelColor = Color.White
                    )
                )
            }
        }
    }
}

@Composable
private fun NuvioSliderRow(
    title: String,
    value: Float,
    valueLabel: String,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Color.White)
            Text(valueLabel, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
        }
        Slider(value = value, onValueChange = onValueChange, valueRange = range)
    }
}

@Composable
private fun LicenseAttributionRow(title: String, body: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(title, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Color.White)
        Text(body, fontSize = 13.sp, lineHeight = 18.sp, color = NuvioTextSecondary)
    }
}
