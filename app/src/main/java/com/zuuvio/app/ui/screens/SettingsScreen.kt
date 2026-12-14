package com.zuuvio.app.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import com.zuuvio.app.data.remote.TraktDeviceCodeResponse
import com.zuuvio.app.model.AccentPreset
import com.zuuvio.app.model.AppFont
import com.zuuvio.app.model.AppSettings
import com.zuuvio.app.model.AspectMode
import com.zuuvio.app.data.reikai.CrashGuard
import com.zuuvio.app.data.reikai.ExternalPlayer
import com.zuuvio.app.data.reikai.OpenSubtitles
import com.zuuvio.app.data.reikai.StreamLang
import com.zuuvio.app.data.reikai.ZuuvioLayout
import com.zuuvio.app.model.BufferPreset
import com.zuuvio.app.model.CardStyle
import com.zuuvio.app.model.CatalogRowConfig
import com.zuuvio.app.model.HeroStyle
import com.zuuvio.app.model.LayoutMode
import com.zuuvio.app.model.RowPlacement
import com.zuuvio.app.model.SubtitleColorPreset
import com.zuuvio.app.model.UserProfile
import com.zuuvio.app.ui.components.nuvioTopSafePadding
import com.zuuvio.app.ui.components.rememberNuvioSafeBottomPadding
import com.zuuvio.app.ui.theme.NuvioBg
import com.zuuvio.app.ui.theme.NuvioBorder
import com.zuuvio.app.ui.theme.NuvioSecondary
import com.zuuvio.app.ui.theme.NuvioSurface
import com.zuuvio.app.ui.theme.NuvioSurfaceElevated
import com.zuuvio.app.ui.theme.NuvioTextPrimary
import com.zuuvio.app.ui.theme.NuvioTextSecondary
import com.zuuvio.app.ui.theme.fontFamilyFor

private enum class SettingsPage(
    val title: String,
    val parent: SettingsPage? = null
) {
    ROOT("Settings"),
    ACCOUNT("Account & Sync", ROOT),
    APPEARANCE("Appearance", ROOT),
    LAYOUT("Layout", ROOT),
    CATALOG_MANAGEMENT("Catalog Management", ROOT),
    CONTENT_DISCOVERY("Content & Discovery", ROOT),
    PLAYBACK("Playback", ROOT),
    PLAYBACK_PLAYER("Player", PLAYBACK),
    PLAYBACK_STREAM_SELECTION("Stream Selection", PLAYBACK),
    PLAYBACK_UP_NEXT("Up Next", PLAYBACK),
    PLAYBACK_SKIP("Skip Segments", PLAYBACK),
    PLAYBACK_INTERFACE("Interface & Gestures", PLAYBACK),
    PLAYBACK_AUDIO("Audio", PLAYBACK),
    PLAYBACK_SUBTITLES("Subtitles", PLAYBACK),
    PLAYBACK_VIDEO("Video & Buffer", PLAYBACK),
    DOWNLOADS("Downloads & Storage", ROOT),
    INTEGRATIONS("Integrations", ROOT),
    ADVANCED("Advanced", ROOT),
    ABOUT("About Zuuvio", ROOT)
}

private data class SettingsSearchEntry(
    val title: String,
    val subtitle: String,
    val targetPage: SettingsPage,
    val icon: ImageVector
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
    onBack: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var currentPage by remember { mutableStateOf(SettingsPage.ROOT) }
    var searchQuery by remember { mutableStateOf("") }
    var showKeysDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<CatalogRowConfig?>(null) }
    var showHiddenCatalogs by remember { mutableStateOf(false) }

    BackHandler(enabled = currentPage != SettingsPage.ROOT) {
        currentPage = currentPage.parent ?: SettingsPage.ROOT
    }

    val searchIndex = remember {
        listOf(
            SettingsSearchEntry("Account & Backup", "Export/import JSON backup & profile sync", SettingsPage.ACCOUNT, Icons.Rounded.AccountCircle),
            SettingsSearchEntry("Theme & Accent Color", "Presets, custom hex color, glass blur", SettingsPage.APPEARANCE, Icons.Rounded.Palette),
            SettingsSearchEntry("Homescreen & Layout", "Hero style, poster/landscape cards, ratings", SettingsPage.LAYOUT, Icons.Rounded.ViewCarousel),
            SettingsSearchEntry("Catalog Management", "Reorder, rename, hide rows & pick hero sources", SettingsPage.CATALOG_MANAGEMENT, Icons.Rounded.ViewList),
            SettingsSearchEntry("TMDB Auto-Enrichment", "Metadata enrichment, kids filter, demo mode", SettingsPage.CONTENT_DISCOVERY, Icons.Rounded.Explore),
            SettingsSearchEntry("Player Engine", "Hardware accel, speed, seek interval, PiP", SettingsPage.PLAYBACK_PLAYER, Icons.Rounded.SmartDisplay),
            SettingsSearchEntry("Stream Selection", "Preferred quality, auto-sort streams", SettingsPage.PLAYBACK_STREAM_SELECTION, Icons.Rounded.Tune),
            SettingsSearchEntry("Up Next", "Auto-play next episode & countdown timing", SettingsPage.PLAYBACK_UP_NEXT, Icons.Rounded.SkipNext),
            SettingsSearchEntry("Skip Segments", "Auto-skip intro overlay & duration", SettingsPage.PLAYBACK_SKIP, Icons.Rounded.FastForward),
            SettingsSearchEntry("Player Interface & Gestures", "Clock/end-time, brightness & volume swipes", SettingsPage.PLAYBACK_INTERFACE, Icons.Rounded.PlayArrow),
            SettingsSearchEntry("Audio Language & Mode", "Preferred audio track & night mode", SettingsPage.PLAYBACK_AUDIO, Icons.Rounded.Audiotrack),
            SettingsSearchEntry("Subtitles & Styling", "Language, font size, color, opacity, delay", SettingsPage.PLAYBACK_SUBTITLES, Icons.Rounded.Subtitles),
            SettingsSearchEntry("Video & Buffer", "Aspect ratio Fit/Fill/Zoom & buffer profile", SettingsPage.PLAYBACK_VIDEO, Icons.Rounded.AspectRatio),
            SettingsSearchEntry("Cache & Watch History", "Clear image cache & Continue Watching", SettingsPage.DOWNLOADS, Icons.Rounded.Download),
            SettingsSearchEntry("TMDB, Trakt & SIMKL", "API keys, client IDs & auto-scrobble", SettingsPage.INTEGRATIONS, Icons.Rounded.Link),
            SettingsSearchEntry("External Player & Reset", "VLC/MX default & reset settings", SettingsPage.ADVANCED, Icons.Rounded.Build),
            SettingsSearchEntry("About Zuuvio", "App version, package name & disclaimer", SettingsPage.ABOUT, Icons.Rounded.Info)
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .nuvioTopSafePadding(),
        contentPadding = PaddingValues(
            start = 20.dp,
            top = 12.dp,
            end = 20.dp,
            bottom = rememberNuvioSafeBottomPadding(if (onBack != null) 32.dp else 104.dp)
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Reikai Header with Back Glass Square Button + Accent Slash Title
        item(key = "header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (currentPage != SettingsPage.ROOT || onBack != null) {
                    Surface(
                        color = NuvioSurface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.12f)),
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                if (currentPage != SettingsPage.ROOT) {
                                    currentPage = currentPage.parent ?: SettingsPage.ROOT
                                } else {
                                    onBack?.invoke()
                                }
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                                tint = NuvioTextPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = currentPage.title,
                        style = if (currentPage == SettingsPage.ROOT) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = NuvioTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (currentPage == SettingsPage.ROOT) {
                        Text(
                            text = "Appearance, catalogs, playback & sources",
                            style = MaterialTheme.typography.labelMedium,
                            color = NuvioTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        if (!statusMessage.isNullOrBlank()) {
            item(key = "status") {
                Surface(
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = statusMessage,
                        style = MaterialTheme.typography.labelMedium,
                        color = NuvioSecondary,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        if (currentPage == SettingsPage.ROOT) {
            // Search Bar on Root Page (matches Nuvio SettingsSearch)
            item(key = "search_bar") {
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
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (searchQuery.isNotBlank()) {
                val matches = searchIndex.filter {
                    it.title.contains(searchQuery, ignoreCase = true) ||
                        it.subtitle.contains(searchQuery, ignoreCase = true)
                }
                item(key = "search_results") {
                    NuvioSettingsGroup {
                        if (matches.isEmpty()) {
                            Text(
                                text = "No matching settings for \"$searchQuery\"",
                                color = NuvioTextSecondary,
                                modifier = Modifier.padding(16.dp)
                            )
                        } else {
                            matches.forEachIndexed { idx, entry ->
                                if (idx > 0) NuvioSettingsDivider()
                                NuvioNavigationRow(
                                    title = entry.title,
                                    description = entry.subtitle,
                                    icon = entry.icon,
                                    onClick = {
                                        searchQuery = ""
                                        currentPage = entry.targetPage
                                    }
                                )
                            }
                        }
                    }
                }
            } else {
                // Reikai Section 1: Personalise
                item(key = "group_personalise") {
                    SettingsSectionBlock("PERSONALISE") {
                        NuvioSettingsGroup {
                            NuvioNavigationRow(
                                title = "Appearance & Fonts",
                                description = "${settings.accentPreset.label} • ${settings.appFont.label}",
                                icon = Icons.Rounded.Palette,
                                pillText = if (settings.amoledBlack) "AMOLED" else "Slate",
                                onClick = { currentPage = SettingsPage.APPEARANCE }
                            )
                            NuvioSettingsDivider()
                            NuvioNavigationRow(
                                title = "Homescreen & Layout",
                                description = "Hero carousel, card style, labels & TV layout",
                                icon = Icons.Rounded.ViewCarousel,
                                pillText = settings.layoutMode.label,
                                onClick = { currentPage = SettingsPage.LAYOUT }
                            )
                        }
                    }
                }

                // Reikai Section 2: Catalogs & Discovery
                item(key = "group_catalogs") {
                    SettingsSectionBlock("HOMESCREEN & DISCOVERY") {
                        NuvioSettingsGroup {
                            NuvioNavigationRow(
                                title = "Catalog Management",
                                description = "Order, pin, rename, hide rows & pick hero sources",
                                icon = Icons.Rounded.ViewList,
                                pillText = "${catalogConfigs.count { it.enabled }} active",
                                onClick = { currentPage = SettingsPage.CATALOG_MANAGEMENT }
                            )
                            NuvioSettingsDivider()
                            NuvioNavigationRow(
                                title = "Content & Discovery",
                                description = "TMDB enrichment, Internet Archive, kids & adult filter",
                                icon = Icons.Rounded.Explore,
                                onClick = { currentPage = SettingsPage.CONTENT_DISCOVERY }
                            )
                        }
                    }
                }

                // Reikai Section 3: Playback
                item(key = "group_playback") {
                    SettingsSectionBlock("PLAYBACK & SUBTITLES") {
                        NuvioSettingsGroup {
                            NuvioNavigationRow(
                                title = "Playback",
                                description = "Player, stream failover, torrents, OpenSubtitles & skip segments",
                                icon = Icons.Rounded.PlayArrow,
                                pillText = settings.preferredQuality,
                                onClick = { currentPage = SettingsPage.PLAYBACK }
                            )
                        }
                    }
                }

                // Reikai Section 4: Accounts, Sync & Sources
                item(key = "group_sources") {
                    SettingsSectionBlock("ACCOUNTS & SOURCES") {
                        NuvioSettingsGroup {
                            NuvioNavigationRow(
                                title = "Profiles & Security Lock",
                                description = "Active: ${activeProfile.avatarEmoji} ${activeProfile.name}",
                                icon = Icons.Rounded.People,
                                pillText = if (activeProfile.isPinLocked) "PIN" else null,
                                onClick = onOpenProfiles
                            )
                            NuvioSettingsDivider()
                            NuvioNavigationRow(
                                title = "Sources Hub",
                                description = "Stremio addons, CloudStream .cs3 & Nuvio JS plugins",
                                icon = Icons.Rounded.Extension,
                                pillText = "$addonsCount",
                                onClick = onOpenAddons
                            )
                            NuvioSettingsDivider()
                            NuvioNavigationRow(
                                title = "Integrations",
                                description = "TMDB, Trakt, SIMKL & external tracking services",
                                icon = Icons.Rounded.Link,
                                pillText = if (settings.traktSyncEnabled || settings.simklSyncEnabled) "Linked" else null,
                                onClick = { currentPage = SettingsPage.INTEGRATIONS }
                            )
                            NuvioSettingsDivider()
                            NuvioNavigationRow(
                                title = "Account & Backup",
                                description = "JSON export/import & profile sync",
                                icon = Icons.Rounded.AccountCircle,
                                onClick = { currentPage = SettingsPage.ACCOUNT }
                            )
                        }
                    }
                }

                // Reikai Section 5: Storage & About
                item(key = "group_system") {
                    SettingsSectionBlock("STORAGE & SYSTEM") {
                        NuvioSettingsGroup {
                            NuvioNavigationRow(
                                title = "Downloads & Storage",
                                description = "Image cache, watch history & local cleanup",
                                icon = Icons.Rounded.Download,
                                onClick = { currentPage = SettingsPage.DOWNLOADS }
                            )
                            NuvioSettingsDivider()
                            NuvioNavigationRow(
                                title = "Advanced",
                                description = "External player routing, source health & reset",
                                icon = Icons.Rounded.Build,
                                onClick = { currentPage = SettingsPage.ADVANCED }
                            )
                            NuvioSettingsDivider()
                            NuvioNavigationRow(
                                title = "About Zuuvio",
                                description = "Version 1.0.0 • CrashGuard • com.zuuvio.app",
                                icon = Icons.Rounded.Info,
                                onClick = { currentPage = SettingsPage.ABOUT }
                            )
                        }
                    }
                }
            }
        } else {
            // Sub-Pages
            when (currentPage) {
                SettingsPage.ACCOUNT -> {
                    item {
                        NuvioSettingsGroup {
                            NuvioNavigationRow(
                                title = "Active Profile: ${activeProfile.avatarEmoji} ${activeProfile.name}",
                                description = if (activeProfile.isKids) "Kids profile active" else "Switch or add household profiles",
                                icon = Icons.Rounded.People,
                                onClick = onOpenProfiles
                            )
                            NuvioSettingsDivider()
                            NuvioNavigationRow(
                                title = "Export Backup (JSON)",
                                description = "Save profiles, addons, library & settings",
                                icon = Icons.Rounded.Backup,
                                onClick = onExportBackup
                            )
                            NuvioSettingsDivider()
                            NuvioNavigationRow(
                                title = "Restore Backup (JSON)",
                                description = "Import previously exported Zuuvio JSON",
                                icon = Icons.Rounded.Restore,
                                onClick = { showImportDialog = true }
                            )
                        }
                    }
                }

                SettingsPage.APPEARANCE -> {
                    item {
                        SettingsSectionBlock("THEME ACCENT") {
                            NuvioSettingsGroup {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        AccentPreset.entries.forEach { preset ->
                                            val selected = settings.customAccentHex.isBlank() && settings.accentPreset == preset
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                                modifier = Modifier.clickable {
                                                    onSaveSettings(settings.copy(accentPreset = preset, customAccentHex = ""))
                                                }
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(40.dp)
                                                        .clip(CircleShape)
                                                        .background(Color(preset.colorHex))
                                                        .border(
                                                            width = if (selected) 2.5.dp else 0.75.dp,
                                                            color = if (selected) Color.White else Color.White.copy(alpha = 0.2f),
                                                            shape = CircleShape
                                                        ),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    if (selected) {
                                                        Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.Black, modifier = Modifier.size(18.dp))
                                                    }
                                                }
                                                Text(preset.label.substringBefore(" "), fontSize = 10.sp, color = NuvioTextSecondary)
                                            }
                                        }
                                    }

                                    var customHex by remember(settings.customAccentHex) { mutableStateOf(settings.customAccentHex) }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = customHex,
                                            onValueChange = { customHex = it },
                                            label = { Text("Custom Hex (#RRGGBB)") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Button(onClick = { onSaveSettings(settings.copy(customAccentHex = customHex.trim())) }) {
                                            Text("Apply")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        SettingsSectionBlock("TYPOGRAPHY") {
                            NuvioSettingsGroup {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    AppFont.entries.forEach { font ->
                                        val selected = settings.appFont == font
                                        Surface(
                                            color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else NuvioSurfaceElevated,
                                            shape = RoundedCornerShape(16.dp),
                                            border = BorderStroke(
                                                1.dp,
                                                if (selected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.08f)
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(16.dp))
                                                .clickable { onSaveSettings(settings.copy(appFont = font)) }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(40.dp)
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .background(Color.Black.copy(alpha = 0.45f)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = "Aa",
                                                        fontFamily = fontFamilyFor(font),
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 16.sp,
                                                        color = if (selected) MaterialTheme.colorScheme.primary else Color.White
                                                    )
                                                }
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = font.label,
                                                        fontFamily = fontFamilyFor(font),
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = NuvioTextPrimary
                                                    )
                                                    Text(
                                                        text = font.tagline,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = NuvioTextSecondary
                                                    )
                                                }
                                                if (selected) {
                                                    Icon(
                                                        Icons.Rounded.Check,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        SettingsSectionBlock("SURFACE & EFFECTS") {
                            NuvioSettingsGroup {
                                NuvioToggleRow(
                                    title = "AMOLED Pure Black",
                                    subtitle = "True #000000 OLED canvas with dark glass surfaces",
                                    checked = settings.amoledBlack,
                                    onCheckedChange = { onSaveSettings(settings.copy(amoledBlack = it)) }
                                )
                                NuvioSettingsDivider()
                                NuvioToggleRow(
                                    title = "NEW / SOON Release Tags",
                                    subtitle = "Show release status pills on Hero and posters",
                                    checked = settings.showNewSoonTags,
                                    onCheckedChange = { onSaveSettings(settings.copy(showNewSoonTags = it)) }
                                )
                                NuvioSettingsDivider()
                                NuvioToggleRow(
                                    title = "Glass & Blur Surfaces",
                                    subtitle = "Frosted Haze floating navigation bar & edges",
                                    checked = settings.enableBlurEffects,
                                    onCheckedChange = { onSaveSettings(settings.copy(enableBlurEffects = it)) }
                                )
                            }
                        }
                    }
                }

                SettingsPage.LAYOUT -> {
                    item {
                        SettingsSectionBlock("HOMESCREEN") {
                            NuvioSettingsGroup {
                                NuvioToggleRow(
                                    title = "Show Hero Spotlight",
                                    subtitle = "Auto-scrolling featured carousel at top of Home",
                                    checked = settings.showHeroBanner,
                                    onCheckedChange = { onSaveSettings(settings.copy(showHeroBanner = it)) }
                                )
                                NuvioSettingsDivider()
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Hero Style", style = MaterialTheme.typography.bodyMedium, color = NuvioTextPrimary)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        HeroStyle.entries.forEach { style ->
                                            FilterChip(
                                                selected = settings.heroStyle == style,
                                                onClick = { onSaveSettings(settings.copy(heroStyle = style)) },
                                                shape = CircleShape,
                                                label = { Text(style.label) }
                                            )
                                        }
                                    }
                                }
                                NuvioSettingsDivider()
                                NuvioToggleRow(
                                    title = "Show Hero Overview",
                                    subtitle = "Display synopsis text inside hero spotlight",
                                    checked = settings.showHeroOverview,
                                    onCheckedChange = { onSaveSettings(settings.copy(showHeroOverview = it)) }
                                )
                                NuvioSettingsDivider()
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Catalog Card Style", style = MaterialTheme.typography.bodyMedium, color = NuvioTextPrimary)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        CardStyle.entries.forEach { style ->
                                            FilterChip(
                                                selected = settings.cardStyle == style,
                                                onClick = { onSaveSettings(settings.copy(cardStyle = style)) },
                                                shape = CircleShape,
                                                label = { Text(style.label) }
                                            )
                                        }
                                    }
                                }
                                NuvioSettingsDivider()
                                NuvioToggleRow(
                                    title = "Poster Rating Badges",
                                    subtitle = "Show IMDb/TMDB star scores on cards",
                                    checked = settings.showRatingBadges,
                                    onCheckedChange = { onSaveSettings(settings.copy(showRatingBadges = it)) }
                                )
                                NuvioSettingsDivider()
                                NuvioToggleRow(
                                    title = "Hide Card Titles",
                                    subtitle = "Clean artwork-only rows on Home",
                                    checked = settings.hideCardLabels,
                                    onCheckedChange = { onSaveSettings(settings.copy(hideCardLabels = it)) }
                                )
                            }
                        }
                    }

                    item {
                        SettingsSectionBlock("DETAILS SCREEN") {
                            NuvioSettingsGroup {
                                NuvioToggleRow(
                                    title = "Show Cast & Crew Row",
                                    subtitle = "Display actor avatars on movie/series details",
                                    checked = settings.showCastRow,
                                    onCheckedChange = { onSaveSettings(settings.copy(showCastRow = it)) }
                                )
                            }
                        }
                    }

                    item {
                        SettingsSectionBlock("CATALOGS") {
                            NuvioSettingsGroup {
                                NuvioNavigationRow(
                                    title = "Catalog Management",
                                    description = "Reorder, pin, rename, hide rows & choose hero sources",
                                    icon = Icons.Rounded.ViewList,
                                    onClick = { currentPage = SettingsPage.CATALOG_MANAGEMENT }
                                )
                            }
                        }
                    }

                    item {
                        SettingsSectionBlock("DEVICE LAYOUT & MINI PLAYER") {
                            NuvioSettingsGroup {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    val hint = ZuuvioLayout.detected?.let { "Detected: ${it.label}" } ?: "Detected: Phone / Tablet"
                                    Text("Layout Mode ($hint)", style = MaterialTheme.typography.bodyMedium, color = NuvioTextPrimary)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        LayoutMode.entries.forEach { mode ->
                                            FilterChip(
                                                selected = settings.layoutMode == mode,
                                                onClick = { onSaveSettings(settings.copy(layoutMode = mode)) },
                                                shape = CircleShape,
                                                label = { Text(mode.label) }
                                            )
                                        }
                                    }
                                }
                                NuvioSettingsDivider()
                                NuvioToggleRow(
                                    title = "Floating Mini-Player",
                                    subtitle = "Minimize video cleanly while browsing Zuuvio",
                                    checked = settings.useMiniPlayer,
                                    onCheckedChange = { onSaveSettings(settings.copy(useMiniPlayer = it)) }
                                )
                            }
                        }
                    }
                }

                SettingsPage.CATALOG_MANAGEMENT -> {
                    val visibleCatalogs = catalogConfigs.filter { it.enabled }
                    val hiddenCatalogs = catalogConfigs.filter { !it.enabled }
                    val heroSourceCount = visibleCatalogs.count { it.heroSourceEnabled }

                    item(key = "catalog_summary") {
                        NuvioSettingsGroup {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "${visibleCatalogs.size} visible • ${hiddenCatalogs.size} hidden • $heroSourceCount in Hero",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = NuvioTextPrimary
                                )
                                Text(
                                    text = "Customize Home row order, pin priority rows, rename titles, or choose which catalogs feed the Hero banner.",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = NuvioTextSecondary
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    OutlinedButton(
                                        onClick = onRefreshCatalogs,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Refresh")
                                    }
                                    OutlinedButton(
                                        onClick = onResetCatalogs,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Reset Order")
                                    }
                                }
                            }
                        }
                    }

                    item(key = "catalog_behavior") {
                        SettingsSectionBlock("CATALOG BEHAVIOR") {
                            NuvioSettingsGroup {
                                NuvioToggleRow(
                                    title = "Follow Addons Order",
                                    subtitle = "Sync row order automatically to installed addons",
                                    checked = settings.followAddonsOrder,
                                    onCheckedChange = { onSaveSettings(settings.copy(followAddonsOrder = it)) }
                                )
                                NuvioSettingsDivider()
                                NuvioToggleRow(
                                    title = "Hide Unreleased Content",
                                    subtitle = "Filter out titles with future release years from Home",
                                    checked = settings.hideUnreleasedContent,
                                    onCheckedChange = { onSaveSettings(settings.copy(hideUnreleasedContent = it)) }
                                )
                            }
                        }
                    }

                    item(key = "visible_catalogs") {
                        SettingsSectionBlock("VISIBLE ROWS (${visibleCatalogs.size})") {
                            if (visibleCatalogs.isEmpty()) {
                                NuvioSettingsGroup {
                                    Text(
                                        text = "No visible catalog rows. Restore rows from Hidden Rows below or enable an addon.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = NuvioTextSecondary,
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                            } else {
                                NuvioSettingsGroup {
                                    visibleCatalogs.forEachIndexed { idx, cfg ->
                                        CatalogConfigManageRow(
                                            config = cfg,
                                            canMoveUp = idx > 0 && !settings.followAddonsOrder,
                                            canMoveDown = idx < visibleCatalogs.lastIndex && !settings.followAddonsOrder,
                                            onMoveUp = { onMoveCatalog(cfg.id, -1) },
                                            onMoveDown = { onMoveCatalog(cfg.id, 1) },
                                            onCyclePlacement = {
                                                val nextPlacement = when (cfg.placement) {
                                                    RowPlacement.DEFAULT -> RowPlacement.PIN_TOP
                                                    RowPlacement.PIN_TOP -> RowPlacement.PIN_BOTTOM
                                                    RowPlacement.PIN_BOTTOM -> RowPlacement.DEFAULT
                                                }
                                                onSetCatalogPlacement(cfg.id, nextPlacement)
                                            },
                                            onToggleHeroSource = { onToggleCatalogHeroSource(cfg.id) },
                                            onRenameClick = { renameTarget = cfg },
                                            onToggleVisibility = { onToggleCatalogEnabled(cfg.id) }
                                        )
                                        if (idx < visibleCatalogs.lastIndex) {
                                            NuvioSettingsDivider()
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (hiddenCatalogs.isNotEmpty()) {
                        item(key = "hidden_catalogs") {
                            SettingsSectionBlock("HIDDEN ROWS (${hiddenCatalogs.size})") {
                                NuvioSettingsGroup {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { showHiddenCatalogs = !showHiddenCatalogs }
                                            .padding(horizontal = 16.dp, vertical = 14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (showHiddenCatalogs) "Hide hidden rows" else "Show ${hiddenCatalogs.size} hidden row(s)",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = NuvioTextPrimary
                                        )
                                        Icon(
                                            imageVector = if (showHiddenCatalogs) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                            contentDescription = null,
                                            tint = NuvioTextSecondary
                                        )
                                    }
                                    if (showHiddenCatalogs) {
                                        hiddenCatalogs.forEach { cfg ->
                                            NuvioSettingsDivider()
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                                    Text(
                                                        text = cfg.displayTitle,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = NuvioTextPrimary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = cfg.sourceLabel,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = NuvioTextSecondary
                                                    )
                                                }
                                                TextButton(onClick = { onToggleCatalogEnabled(cfg.id) }) {
                                                    Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("Show")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                SettingsPage.CONTENT_DISCOVERY -> {
                    item {
                        NuvioSettingsGroup {
                            NuvioToggleRow(
                                title = "TMDB Auto-Enrichment",
                                subtitle = "Fill missing artwork, cast & trailers via TMDB",
                                checked = settings.tmdbAutoEnrich,
                                onCheckedChange = { onSaveSettings(settings.copy(tmdbAutoEnrich = it)) }
                            )
                            NuvioSettingsDivider()
                            NuvioToggleRow(
                                title = "Kids-Safe Genre Filter",
                                subtitle = "Hide Horror, Crime & Thriller titles from catalogs",
                                checked = settings.kidsSafeFilter,
                                onCheckedChange = { onSaveSettings(settings.copy(kidsSafeFilter = it)) }
                            )
                            NuvioSettingsDivider()
                            NuvioToggleRow(
                                title = "Open Cinema Demo Fallback",
                                subtitle = "Show Creative Commons test streams if offline/empty",
                                checked = settings.showDemoFallback,
                                onCheckedChange = { onSaveSettings(settings.copy(showDemoFallback = it)) }
                            )
                            NuvioSettingsDivider()
                            NuvioToggleRow(
                                title = "Free Public-Domain Films (Archive)",
                                subtitle = "Show classic public-domain movies from Internet Archive",
                                checked = settings.showArchiveFreeFilms,
                                onCheckedChange = { onSaveSettings(settings.copy(showArchiveFreeFilms = it)) }
                            )
                            NuvioSettingsDivider()
                            NuvioToggleRow(
                                title = "Include 18+ Adult Content",
                                subtitle = "Allow mature titles in TMDB discovery & search",
                                checked = settings.includeAdultContent,
                                onCheckedChange = { onSaveSettings(settings.copy(includeAdultContent = it)) }
                            )
                        }
                    }
                }

                SettingsPage.PLAYBACK -> {
                    item {
                        NuvioSettingsGroup {
                            NuvioNavigationRow(
                                title = "Player",
                                description = "Hardware decode, speed (${settings.defaultPlaybackSpeed}x), seek (${settings.seekIntervalSeconds}s) & PiP",
                                icon = Icons.Rounded.SmartDisplay,
                                onClick = { currentPage = SettingsPage.PLAYBACK_PLAYER }
                            )
                            NuvioSettingsDivider()
                            NuvioNavigationRow(
                                title = "Stream Selection",
                                description = "Preferred quality: ${settings.preferredQuality}",
                                icon = Icons.Rounded.Tune,
                                onClick = { currentPage = SettingsPage.PLAYBACK_STREAM_SELECTION }
                            )
                            NuvioSettingsDivider()
                            NuvioNavigationRow(
                                title = "Up Next",
                                description = if (settings.autoPlayNextEpisode) "Auto-play enabled (${settings.nextEpisodePromptSeconds}s prompt)" else "Auto-play disabled",
                                icon = Icons.Rounded.SkipNext,
                                onClick = { currentPage = SettingsPage.PLAYBACK_UP_NEXT }
                            )
                            NuvioSettingsDivider()
                            NuvioNavigationRow(
                                title = "Skip Segments",
                                description = if (settings.autoSkipIntro) "Skip Intro enabled (${settings.introEndSeconds}s)" else "Disabled",
                                icon = Icons.Rounded.FastForward,
                                onClick = { currentPage = SettingsPage.PLAYBACK_SKIP }
                            )
                            NuvioSettingsDivider()
                            NuvioNavigationRow(
                                title = "Interface & Gestures",
                                description = "Clock/end-time overlay, brightness & volume swipes",
                                icon = Icons.Rounded.PlayArrow,
                                onClick = { currentPage = SettingsPage.PLAYBACK_INTERFACE }
                            )
                            NuvioSettingsDivider()
                            NuvioNavigationRow(
                                title = "Audio",
                                description = "Preferred language: ${settings.preferredAudioLang.uppercase()}",
                                icon = Icons.Rounded.Audiotrack,
                                onClick = { currentPage = SettingsPage.PLAYBACK_AUDIO }
                            )
                            NuvioSettingsDivider()
                            NuvioNavigationRow(
                                title = "Subtitles",
                                description = "Language: ${settings.preferredSubtitleLang.uppercase()} • ${settings.subtitleFontSizeSp.toInt()}sp",
                                icon = Icons.Rounded.Subtitles,
                                onClick = { currentPage = SettingsPage.PLAYBACK_SUBTITLES }
                            )
                            NuvioSettingsDivider()
                            NuvioNavigationRow(
                                title = "Video & Buffer",
                                description = "${settings.defaultAspectMode.label} • ${settings.bufferPreset.label}",
                                icon = Icons.Rounded.AspectRatio,
                                onClick = { currentPage = SettingsPage.PLAYBACK_VIDEO }
                            )
                        }
                    }
                }

                SettingsPage.PLAYBACK_PLAYER -> {
                    item {
                        NuvioSettingsGroup {
                            NuvioToggleRow(
                                title = "Hardware Acceleration",
                                subtitle = "Prefer MediaCodec hardware video decoders",
                                checked = settings.hardwareAcceleration,
                                onCheckedChange = { onSaveSettings(settings.copy(hardwareAcceleration = it)) }
                            )
                            NuvioSettingsDivider()
                            NuvioToggleRow(
                                title = "Picture-in-Picture (PiP)",
                                subtitle = "Show PiP button in player top bar",
                                checked = settings.enablePip,
                                onCheckedChange = { onSaveSettings(settings.copy(enablePip = it)) }
                            )
                            NuvioSettingsDivider()
                            NuvioToggleRow(
                                title = "Use External Player by Default",
                                subtitle = "Launch streams directly in VLC / MX Player",
                                checked = settings.useExternalPlayer,
                                onCheckedChange = { onSaveSettings(settings.copy(useExternalPlayer = it)) }
                            )
                            NuvioSettingsDivider()
                            NuvioToggleRow(
                                title = "Haptic Feedback",
                                subtitle = "Crisp tactile feedback on player & UI controls",
                                checked = settings.enableHaptics,
                                onCheckedChange = { onSaveSettings(settings.copy(enableHaptics = it)) }
                            )
                            NuvioSettingsDivider()
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Seek Interval", style = MaterialTheme.typography.bodyMedium, color = NuvioTextPrimary)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(5, 10, 15, 30).forEach { sec ->
                                        FilterChip(
                                            selected = settings.seekIntervalSeconds == sec,
                                            onClick = { onSaveSettings(settings.copy(seekIntervalSeconds = sec)) },
                                            shape = CircleShape,
                                            label = { Text("${sec}s") }
                                        )
                                    }
                                }
                                Text("Default Playback Speed", style = MaterialTheme.typography.bodyMedium, color = NuvioTextPrimary)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(0.75f, 1.0f, 1.25f, 1.5f).forEach { speed ->
                                        FilterChip(
                                            selected = settings.defaultPlaybackSpeed == speed,
                                            onClick = { onSaveSettings(settings.copy(defaultPlaybackSpeed = speed)) },
                                            shape = CircleShape,
                                            label = { Text("${speed}x") }
                                        )
                                    }
                                }
                                Text("Controls Auto-Hide Delay", style = MaterialTheme.typography.bodyMedium, color = NuvioTextPrimary)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(3, 4, 6, 8).forEach { sec ->
                                        FilterChip(
                                            selected = settings.controlsHideDelaySeconds == sec,
                                            onClick = { onSaveSettings(settings.copy(controlsHideDelaySeconds = sec)) },
                                            shape = CircleShape,
                                            label = { Text("${sec}s") }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                SettingsPage.PLAYBACK_STREAM_SELECTION -> {
                    item {
                        NuvioSettingsGroup {
                            NuvioToggleRow(
                                title = "Auto-Resolve Best Stream",
                                subtitle = "Automatically probe top-ranked links and start playback on Play",
                                checked = settings.autoResolveBestStream,
                                onCheckedChange = { onSaveSettings(settings.copy(autoResolveBestStream = it)) }
                            )
                            NuvioSettingsDivider()
                            NuvioToggleRow(
                                title = "Allow Torrent Streaming (P2P)",
                                subtitle = "Stream magnet & infoHash results directly with seeking",
                                checked = settings.allowTorrentStreams,
                                onCheckedChange = { onSaveSettings(settings.copy(allowTorrentStreams = it)) }
                            )
                            NuvioSettingsDivider()
                            NuvioToggleRow(
                                title = "Smart Auto-Failover",
                                subtitle = "Switch to the next working backup stream automatically if playback fails",
                                checked = settings.autoFailoverStream,
                                onCheckedChange = { onSaveSettings(settings.copy(autoFailoverStream = it)) }
                            )
                            NuvioSettingsDivider()
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Preferred Quality", style = MaterialTheme.typography.bodyMedium, color = NuvioTextPrimary)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("Auto", "4K", "1080p", "720p").forEach { q ->
                                        FilterChip(
                                            selected = settings.preferredQuality.equals(q, ignoreCase = true),
                                            onClick = { onSaveSettings(settings.copy(preferredQuality = q)) },
                                            shape = CircleShape,
                                            label = { Text(q) }
                                        )
                                    }
                                }
                                Text("Maximum Resolution Cap", style = MaterialTheme.typography.bodyMedium, color = NuvioTextPrimary)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(0 to "Best", 2160 to "4K", 1080 to "1080p", 720 to "720p", 480 to "480p").forEach { (cap, label) ->
                                        FilterChip(
                                            selected = settings.maxStreamQualityCap == cap,
                                            onClick = { onSaveSettings(settings.copy(maxStreamQualityCap = cap)) },
                                            shape = CircleShape,
                                            label = { Text(label) }
                                        )
                                    }
                                }
                                Text("Default Stream Language Filter", style = MaterialTheme.typography.bodyMedium, color = NuvioTextPrimary)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(StreamLang.ANY, StreamLang.ENGLISH, StreamLang.HINDI, StreamLang.TAMIL, StreamLang.TELUGU, StreamLang.KOREAN, StreamLang.SPANISH).forEach { l ->
                                        FilterChip(
                                            selected = settings.preferredStreamLangCode.equals(l.code, true),
                                            onClick = { onSaveSettings(settings.copy(preferredStreamLangCode = l.code)) },
                                            shape = CircleShape,
                                            label = { Text(l.label) }
                                        )
                                    }
                                }
                            }
                            NuvioSettingsDivider()
                            NuvioToggleRow(
                                title = "Auto-Sort Streams by Rank",
                                subtitle = "Score streams by codec hardware support, speed, seeders & source health",
                                checked = settings.autoSortStreamsByQuality,
                                onCheckedChange = { onSaveSettings(settings.copy(autoSortStreamsByQuality = it)) }
                            )
                            NuvioSettingsDivider()
                            NuvioNavigationRow(
                                title = "Reset Source Health Memory",
                                description = "Clear slow/failed source penalties so every addon is retried cleanly",
                                icon = Icons.Rounded.RestartAlt,
                                onClick = onResetSourceHealth
                            )
                        }
                    }
                }

                SettingsPage.PLAYBACK_UP_NEXT -> {
                    item {
                        NuvioSettingsGroup {
                            NuvioToggleRow(
                                title = "Auto-Play Next Episode",
                                subtitle = "Automatically play the next episode when finished",
                                checked = settings.autoPlayNextEpisode,
                                onCheckedChange = { onSaveSettings(settings.copy(autoPlayNextEpisode = it)) }
                            )
                            NuvioSettingsDivider()
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Next Episode Overlay Timing", style = MaterialTheme.typography.bodyMedium, color = NuvioTextPrimary)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(15, 30, 45, 60).forEach { sec ->
                                        FilterChip(
                                            selected = settings.nextEpisodePromptSeconds == sec,
                                            onClick = { onSaveSettings(settings.copy(nextEpisodePromptSeconds = sec)) },
                                            shape = CircleShape,
                                            label = { Text("${sec}s left") }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                SettingsPage.PLAYBACK_SKIP -> {
                    item {
                        NuvioSettingsGroup {
                            NuvioToggleRow(
                                title = "Auto-Skip Intro Button",
                                subtitle = "Display Skip Intro pill during opening sequence",
                                checked = settings.autoSkipIntro,
                                onCheckedChange = { onSaveSettings(settings.copy(autoSkipIntro = it)) }
                            )
                            NuvioSettingsDivider()
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Intro End Timestamp", style = MaterialTheme.typography.bodyMedium, color = NuvioTextPrimary)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(85, 95, 110, 120).forEach { sec ->
                                        FilterChip(
                                            selected = settings.introEndSeconds == sec,
                                            onClick = { onSaveSettings(settings.copy(introEndSeconds = sec)) },
                                            shape = CircleShape,
                                            label = { Text("${sec}s") }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                SettingsPage.PLAYBACK_INTERFACE -> {
                    item {
                        NuvioSettingsGroup {
                            NuvioToggleRow(
                                title = "Clock & End-Time Overlay",
                                subtitle = "Show current time & estimated finish time in player",
                                checked = settings.showPlayerClockEndTime,
                                onCheckedChange = { onSaveSettings(settings.copy(showPlayerClockEndTime = it)) }
                            )
                            NuvioSettingsDivider()
                            NuvioToggleRow(
                                title = "Brightness Swipe Gesture",
                                subtitle = "Swipe vertically on left half to adjust brightness",
                                checked = settings.enableBrightnessGesture,
                                onCheckedChange = { onSaveSettings(settings.copy(enableBrightnessGesture = it)) }
                            )
                            NuvioSettingsDivider()
                            NuvioToggleRow(
                                title = "Volume Swipe Gesture",
                                subtitle = "Swipe vertically on right half to adjust volume",
                                checked = settings.enableVolumeGesture,
                                onCheckedChange = { onSaveSettings(settings.copy(enableVolumeGesture = it)) }
                            )
                            NuvioSettingsDivider()
                            NuvioToggleRow(
                                title = "Double-Tap to Seek",
                                subtitle = "Double-tap left/right edges to jump",
                                checked = settings.enableDoubleTapSeek,
                                onCheckedChange = { onSaveSettings(settings.copy(enableDoubleTapSeek = it)) }
                            )
                        }
                    }
                }

                SettingsPage.PLAYBACK_AUDIO -> {
                    item {
                        NuvioSettingsGroup {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Preferred Audio Language", style = MaterialTheme.typography.bodyMedium, color = NuvioTextPrimary)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("eng" to "English", "hin" to "Hindi", "jpn" to "Japanese", "spa" to "Spanish", "" to "Original").forEach { (code, label) ->
                                        FilterChip(
                                            selected = settings.preferredAudioLang == code,
                                            onClick = { onSaveSettings(settings.copy(preferredAudioLang = code)) },
                                            shape = CircleShape,
                                            label = { Text(label) }
                                        )
                                    }
                                }
                            }
                            NuvioSettingsDivider()
                            NuvioToggleRow(
                                title = "Night Mode Audio",
                                subtitle = "Normalize dynamic range for late-night viewing",
                                checked = settings.nightModeAudio,
                                onCheckedChange = { onSaveSettings(settings.copy(nightModeAudio = it)) }
                            )
                        }
                    }
                }

                SettingsPage.PLAYBACK_SUBTITLES -> {
                    item {
                        NuvioSettingsGroup {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Default Subtitle Language", style = MaterialTheme.typography.bodyMedium, color = NuvioTextPrimary)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("off" to "Off / Addons", "eng" to "English", "hin" to "Hindi", "spa" to "Spanish").forEach { (code, label) ->
                                        FilterChip(
                                            selected = settings.preferredSubtitleLang == code,
                                            onClick = { onSaveSettings(settings.copy(preferredSubtitleLang = code)) },
                                            shape = CircleShape,
                                            label = { Text(label) }
                                        )
                                    }
                                }
                                Text("Font Size: ${settings.subtitleFontSizeSp.toInt()} sp", style = MaterialTheme.typography.labelMedium, color = NuvioTextSecondary)
                                Slider(
                                    value = settings.subtitleFontSizeSp,
                                    onValueChange = { onSaveSettings(settings.copy(subtitleFontSizeSp = it)) },
                                    valueRange = 12f..30f
                                )
                                Text("Text Color", style = MaterialTheme.typography.bodyMedium, color = NuvioTextPrimary)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    SubtitleColorPreset.entries.forEach { preset ->
                                        FilterChip(
                                            selected = settings.subtitleColorPreset == preset,
                                            onClick = { onSaveSettings(settings.copy(subtitleColorPreset = preset)) },
                                            shape = CircleShape,
                                            label = { Text(preset.label) }
                                        )
                                    }
                                }
                                Text("Background Opacity: ${(settings.subtitleBgOpacity * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = NuvioTextSecondary)
                                Slider(
                                    value = settings.subtitleBgOpacity,
                                    onValueChange = { onSaveSettings(settings.copy(subtitleBgOpacity = it)) },
                                    valueRange = 0f..1f
                                )
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Delay: ${settings.subtitleDelayMs} ms", style = MaterialTheme.typography.labelMedium, color = NuvioTextSecondary, modifier = Modifier.weight(1f))
                                    OutlinedButton(onClick = { onSaveSettings(settings.copy(subtitleDelayMs = settings.subtitleDelayMs - 500L)) }) { Text("-0.5s") }
                                    OutlinedButton(onClick = { onSaveSettings(settings.copy(subtitleDelayMs = 0L)) }) { Text("0") }
                                    OutlinedButton(onClick = { onSaveSettings(settings.copy(subtitleDelayMs = settings.subtitleDelayMs + 500L)) }) { Text("+0.5s") }
                                }
                            }
                            NuvioSettingsDivider()
                            NuvioToggleRow(
                                title = "OpenSubtitles Online Search",
                                subtitle = "Search & download subtitles in-player (no account needed)",
                                checked = settings.enableOpenSubtitles,
                                onCheckedChange = { onSaveSettings(settings.copy(enableOpenSubtitles = it)) }
                            )
                            NuvioSettingsDivider()
                            NuvioToggleRow(
                                title = "Include Hearing Impaired (HI)",
                                subtitle = "Show HI / SDH results when searching OpenSubtitles",
                                checked = settings.openSubtitlesIncludeHi,
                                onCheckedChange = { onSaveSettings(settings.copy(openSubtitlesIncludeHi = it)) }
                            )
                            NuvioSettingsDivider()
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("OpenSubtitles Search Languages", style = MaterialTheme.typography.bodyMedium, color = NuvioTextPrimary)
                                val currentOsLangs = settings.openSubtitlesLanguages.split(',').map { it.trim().lowercase() }.filter { it.isNotBlank() }.toSet()
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OpenSubtitles.commonLanguages.take(12).forEach { code ->
                                        val selected = code in currentOsLangs
                                        FilterChip(
                                            selected = selected,
                                            onClick = {
                                                val next = if (selected) (currentOsLangs - code).ifEmpty { setOf("en") } else currentOsLangs + code
                                                onSaveSettings(settings.copy(openSubtitlesLanguages = next.joinToString(",")))
                                            },
                                            shape = CircleShape,
                                            label = { Text(OpenSubtitles.languageName(code), fontSize = 11.sp) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                SettingsPage.PLAYBACK_VIDEO -> {
                    item {
                        NuvioSettingsGroup {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Default Aspect Mode", style = MaterialTheme.typography.bodyMedium, color = NuvioTextPrimary)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    AspectMode.entries.forEach { mode ->
                                        FilterChip(
                                            selected = settings.defaultAspectMode == mode,
                                            onClick = { onSaveSettings(settings.copy(defaultAspectMode = mode)) },
                                            shape = CircleShape,
                                            label = { Text(mode.label) }
                                        )
                                    }
                                }
                                Text("Buffer Profile", style = MaterialTheme.typography.bodyMedium, color = NuvioTextPrimary)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    BufferPreset.entries.forEach { preset ->
                                        FilterChip(
                                            selected = settings.bufferPreset == preset,
                                            onClick = { onSaveSettings(settings.copy(bufferPreset = preset)) },
                                            shape = CircleShape,
                                            label = { Text(preset.label) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                SettingsPage.DOWNLOADS -> {
                    item {
                        NuvioSettingsGroup {
                            NuvioNavigationRow(
                                title = "Clear Image Cache",
                                description = "Remove cached poster and backdrop artwork",
                                icon = Icons.Rounded.CleaningServices,
                                onClick = { onClearImageCache(context) }
                            )
                            NuvioSettingsDivider()
                            NuvioNavigationRow(
                                title = "Clear Watch History",
                                description = "Reset Continue Watching for ${activeProfile.name}",
                                icon = Icons.Rounded.DeleteSweep,
                                onClick = onClearHistory
                            )
                        }
                    }
                }

                SettingsPage.INTEGRATIONS -> {
                    item {
                        NuvioSettingsGroup {
                            NuvioNavigationRow(
                                title = "Configure API Keys (TMDB / Trakt / SIMKL)",
                                description = if (settings.tmdbApiKey.isBlank()) "TMDB key not set — tap to configure" else "TMDB key active",
                                icon = Icons.Rounded.Key,
                                onClick = { showKeysDialog = true }
                            )
                            NuvioSettingsDivider()
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = if (settings.traktAccessToken.isNotBlank()) {
                                        "Trakt Connected ${if (settings.traktUsername.isNotBlank()) "(@${settings.traktUsername})" else ""}"
                                    } else {
                                        "Trakt Device Pairing"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = NuvioTextPrimary
                                )
                                if (!traktAuthStatus.isNullOrBlank()) {
                                    Text(traktAuthStatus, style = MaterialTheme.typography.labelMedium, color = NuvioSecondary)
                                }
                                if (traktDeviceCode != null) {
                                    Surface(
                                        color = NuvioSurfaceElevated,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text("Activation Code: ${traktDeviceCode.userCode}", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color.White)
                                            Text("Open ${traktDeviceCode.verificationUrl} and enter this code.", style = MaterialTheme.typography.labelMedium, color = NuvioTextSecondary)
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                OutlinedButton(onClick = {
                                                    clipboard.setText(AnnotatedString(traktDeviceCode.userCode))
                                                }) { Text("Copy Code") }
                                                OutlinedButton(onClick = {
                                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(traktDeviceCode.verificationUrl)))
                                                }) { Text("Activate") }
                                                Button(onClick = onVerifyTraktPairing) { Text("Verify") }
                                            }
                                        }
                                    }
                                } else if (settings.traktAccessToken.isBlank()) {
                                    OutlinedButton(onClick = onStartTraktPairing, modifier = Modifier.fillMaxWidth()) {
                                        Text("Connect Trakt via Device Code")
                                    }
                                } else {
                                    OutlinedButton(onClick = onDisconnectTrakt, modifier = Modifier.fillMaxWidth()) {
                                        Text("Disconnect Trakt")
                                    }
                                }
                            }
                            NuvioSettingsDivider()
                            NuvioToggleRow(
                                title = "Trakt Sync",
                                subtitle = "Sync watchlist & watched history with Trakt",
                                checked = settings.traktSyncEnabled,
                                onCheckedChange = { onSaveSettings(settings.copy(traktSyncEnabled = it)) }
                            )
                            NuvioSettingsDivider()
                            NuvioToggleRow(
                                title = "SIMKL Sync",
                                subtitle = "Sync movies, series & anime with SIMKL",
                                checked = settings.simklSyncEnabled,
                                onCheckedChange = { onSaveSettings(settings.copy(simklSyncEnabled = it)) }
                            )
                            NuvioSettingsDivider()
                            NuvioToggleRow(
                                title = "Auto-Scrobble Playback",
                                subtitle = "Automatically track playback progress",
                                checked = settings.autoScrobble,
                                onCheckedChange = { onSaveSettings(settings.copy(autoScrobble = it)) }
                            )
                        }
                    }
                }

                SettingsPage.ADVANCED -> {
                    item {
                        NuvioSettingsGroup {
                            NuvioToggleRow(
                                title = "External Player Default",
                                subtitle = "Route streams to VLC / MX Player / mpv",
                                checked = settings.useExternalPlayer,
                                onCheckedChange = { onSaveSettings(settings.copy(useExternalPlayer = it)) }
                            )
                            val externalApps = remember(context) { ExternalPlayer.installed(context) }
                            if (externalApps.isNotEmpty()) {
                                NuvioSettingsDivider()
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Preferred External Player App", style = MaterialTheme.typography.bodyMedium, color = NuvioTextPrimary)
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        FilterChip(
                                            selected = settings.externalPlayerPackage.isBlank(),
                                            onClick = { onSaveSettings(settings.copy(externalPlayerPackage = "")) },
                                            shape = CircleShape,
                                            label = { Text("Ask Every Time") }
                                        )
                                        externalApps.forEach { app ->
                                            FilterChip(
                                                selected = settings.externalPlayerPackage == app.packageName,
                                                onClick = { onSaveSettings(settings.copy(externalPlayerPackage = app.packageName)) },
                                                shape = CircleShape,
                                                label = { Text(app.label) }
                                            )
                                        }
                                    }
                                }
                            }
                            CrashGuard.lastError?.let { errLog ->
                                NuvioSettingsDivider()
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("Last CrashGuard Recovery", style = MaterialTheme.typography.bodyMedium, color = NuvioTextPrimary)
                                    Text(
                                        text = errLog.take(300),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = NuvioTextSecondary
                                    )
                                    TextButton(onClick = { CrashGuard.clearLastError() }) {
                                        Text("Clear Log")
                                    }
                                }
                            }
                            NuvioSettingsDivider()
                            NuvioNavigationRow(
                                title = "LAN Cleartext HTTP Support",
                                description = "Enabled for local media servers (Plex/Jellyfin/HTTP)",
                                icon = Icons.Rounded.CloudSync,
                                onClick = {}
                            )
                            NuvioSettingsDivider()
                            NuvioNavigationRow(
                                title = "Reset All Settings",
                                description = "Restore default Zuuvio appearance & playback settings",
                                icon = Icons.Rounded.RestartAlt,
                                onClick = { showResetConfirm = true }
                            )
                        }
                    }
                }

                SettingsPage.ABOUT -> {
                    item {
                        NuvioSettingsGroup {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Image(
                                        painter = painterResource(R.drawable.ic_zuuvio_logo),
                                        contentDescription = "Zuuvio Logo",
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                    )
                                    Column {
                                        Text("Zuuvio", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                        Text("Version 1.1.0 • com.zuuvio.app", style = MaterialTheme.typography.labelMedium, color = NuvioTextSecondary)
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Zuuvio combines a Nuvio-inspired interface with multi-source playback (Stremio HTTP addons, CloudStream .cs3 plugins, Nuvio JS scrapers in QuickJS, P2P Torrent streaming, Internet Archive public-domain films, OpenSubtitles REST API, and TheIntroDB skip segments). It does not host or distribute media content.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = NuvioTextSecondary
                                )
                            }
                        }
                    }
                }

                SettingsPage.ROOT -> Unit
            }
        }

        item(key = "footer") {
            Text(
                text = "Zuuvio v1.0.0 • com.zuuvio.app",
                style = MaterialTheme.typography.labelMedium,
                color = NuvioTextSecondary.copy(alpha = 0.6f),
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
            )
        }
    }

    if (showKeysDialog) {
        var tmdbKey by remember(settings.tmdbApiKey) { mutableStateOf(settings.tmdbApiKey) }
        var traktId by remember(settings.traktClientId) { mutableStateOf(settings.traktClientId) }
        var traktSecret by remember(settings.traktClientSecret) { mutableStateOf(settings.traktClientSecret) }
        var simklId by remember(settings.simklClientId) { mutableStateOf(settings.simklClientId) }

        AlertDialog(
            onDismissRequest = { showKeysDialog = false },
            title = { Text("Metadata & Tracking Keys") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = tmdbKey,
                        onValueChange = { tmdbKey = it },
                        label = { Text("TMDB API Key (v3)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = traktId,
                        onValueChange = { traktId = it },
                        label = { Text("Trakt Client ID") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = traktSecret,
                        onValueChange = { traktSecret = it },
                        label = { Text("Trakt Client Secret (for Device Auth)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = simklId,
                        onValueChange = { simklId = it },
                        label = { Text("SIMKL Client ID") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveSettings(
                            settings.copy(
                                tmdbApiKey = tmdbKey.trim(),
                                traktClientId = traktId.trim(),
                                traktClientSecret = traktSecret.trim(),
                                simklClientId = simklId.trim()
                            )
                        )
                        showKeysDialog = false
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showKeysDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (exportedBackupJson != null) {
        AlertDialog(
            onDismissRequest = onDismissExportedBackup,
            title = { Text("Zuuvio Backup JSON") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Copy this JSON to save your profiles, addons, library & settings:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = NuvioTextSecondary
                    )
                    Surface(
                        color = NuvioSurfaceElevated,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                    ) {
                        Text(
                            text = exportedBackupJson.take(1500),
                            style = MaterialTheme.typography.labelMedium,
                            color = NuvioTextPrimary,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        clipboard.setText(AnnotatedString(exportedBackupJson))
                        onDismissExportedBackup()
                    }
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Copy Full JSON")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissExportedBackup) { Text("Close") }
            }
        )
    }

    if (showImportDialog) {
        var pasteJson by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text("Restore Backup JSON") },
            text = {
                OutlinedTextField(
                    value = pasteJson,
                    onValueChange = { pasteJson = it },
                    label = { Text("Paste exported backup JSON") },
                    minLines = 4,
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (pasteJson.isNotBlank()) {
                            onImportBackup(pasteJson)
                            showImportDialog = false
                        }
                    }
                ) {
                    Text("Restore")
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Reset All Settings?") },
            text = { Text("This restores appearance, playback, subtitles, and integration toggles to defaults. Profiles and addons are kept.") },
            confirmButton = {
                Button(
                    onClick = {
                        onResetSettings()
                        showResetConfirm = false
                    }
                ) {
                    Text("Reset")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("Cancel") }
            }
        )
    }

    renameTarget?.let { target ->
        var customName by remember(target.id) { mutableStateOf(target.customDisplayName) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename Catalog Row") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Original: ${target.originalTitle} (${target.sourceLabel})",
                        style = MaterialTheme.typography.labelMedium,
                        color = NuvioTextSecondary
                    )
                    OutlinedTextField(
                        value = customName,
                        onValueChange = { customName = it },
                        label = { Text("Custom Display Name") },
                        placeholder = { Text(target.originalTitle) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRenameCatalog(target.id, customName)
                        renameTarget = null
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (target.customDisplayName.isNotBlank()) {
                        TextButton(
                            onClick = {
                                onRenameCatalog(target.id, "")
                                renameTarget = null
                            }
                        ) {
                            Text("Reset")
                        }
                    }
                    TextButton(onClick = { renameTarget = null }) { Text("Cancel") }
                }
            }
        )
    }
}

@Composable
private fun CatalogConfigManageRow(
    config: CatalogRowConfig,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onCyclePlacement: () -> Unit,
    onToggleHeroSource: () -> Unit,
    onRenameClick: () -> Unit,
    onToggleVisibility: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    text = config.displayTitle,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = NuvioTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val subtitleText = if (config.customDisplayName.isNotBlank()) {
                    "${config.sourceLabel} • Original: ${config.originalTitle}"
                } else {
                    config.sourceLabel
                }
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.labelMedium,
                    color = NuvioTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    onClick = onCyclePlacement,
                    shape = CircleShape,
                    color = if (config.placement != RowPlacement.DEFAULT) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                    } else {
                        NuvioSurfaceElevated
                    },
                    border = BorderStroke(
                        0.75.dp,
                        if (config.placement != RowPlacement.DEFAULT) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.08f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = "Pin placement",
                            tint = if (config.placement != RowPlacement.DEFAULT) MaterialTheme.colorScheme.primary else NuvioTextSecondary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = when (config.placement) {
                                RowPlacement.PIN_TOP -> "Top"
                                RowPlacement.PIN_BOTTOM -> "Bottom"
                                RowPlacement.DEFAULT -> "Auto"
                            },
                            fontSize = 11.sp,
                            color = if (config.placement != RowPlacement.DEFAULT) MaterialTheme.colorScheme.primary else NuvioTextSecondary
                        )
                    }
                }

                IconButton(
                    onClick = onToggleHeroSource,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = if (config.heroSourceEnabled) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        contentDescription = if (config.heroSourceEnabled) "Included in Hero" else "Add to Hero",
                        tint = if (config.heroSourceEnabled) MaterialTheme.colorScheme.primary else NuvioTextSecondary,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onMoveUp,
                    enabled = canMoveUp,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowUp,
                        contentDescription = "Move Up",
                        tint = if (canMoveUp) NuvioTextPrimary else NuvioTextSecondary.copy(alpha = 0.35f),
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = onMoveDown,
                    enabled = canMoveDown,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Move Down",
                        tint = if (canMoveDown) NuvioTextPrimary else NuvioTextSecondary.copy(alpha = 0.35f),
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = onRenameClick,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Rename",
                        tint = NuvioTextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            TextButton(
                onClick = onToggleVisibility,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.VisibilityOff,
                    contentDescription = null,
                    tint = NuvioTextSecondary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text("Hide", fontSize = 12.sp, color = NuvioTextSecondary)
            }
        }
    }
}

@Composable
private fun SettingsSectionBlock(
    title: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            modifier = Modifier.padding(horizontal = 4.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(13.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
            )
            Text(
                text = title,
                fontSize = 11.sp,
                letterSpacing = 1.sp,
                fontWeight = FontWeight.Bold,
                color = NuvioTextSecondary
            )
        }
        content()
    }
}

@Composable
private fun NuvioSettingsGroup(
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        color = NuvioSurface,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(content = content)
    }
}

@Composable
private fun NuvioSettingsDivider() {
    HorizontalDivider(
        color = Color.White.copy(alpha = 0.06f),
        thickness = 0.75.dp,
        modifier = Modifier.padding(horizontal = 18.dp)
    )
}

@Composable
private fun NuvioNavigationRow(
    title: String,
    description: String?,
    icon: ImageVector,
    pillText: String? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = 16.dp, top = 14.dp, end = 14.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                .border(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f), RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(21.dp))
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = NuvioTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!description.isNullOrBlank()) {
                Text(
                    text = description,
                    style = MaterialTheme.typography.labelMedium,
                    lineHeight = 16.sp,
                    color = NuvioTextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (!pillText.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(0.5.dp, Color.White.copy(alpha = 0.12f), CircleShape)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = pillText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = NuvioTextPrimary,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = NuvioTextSecondary)
        }
    }
}

@Composable
private fun NuvioToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 14.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = NuvioTextPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelMedium,
                lineHeight = 16.sp,
                color = NuvioTextSecondary
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
