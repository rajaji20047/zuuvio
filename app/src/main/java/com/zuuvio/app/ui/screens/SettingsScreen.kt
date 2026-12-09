package com.zuuvio.app.ui.screens

import android.content.Context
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
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.MovieFilter
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zuuvio.app.model.AccentPreset
import com.zuuvio.app.model.AppSettings
import com.zuuvio.app.model.CardStyle
import com.zuuvio.app.model.SubtitleColorPreset
import com.zuuvio.app.model.UserProfile
import com.zuuvio.app.ui.theme.NuvioBg
import com.zuuvio.app.ui.theme.NuvioSecondary
import com.zuuvio.app.ui.theme.NuvioSurface
import com.zuuvio.app.ui.theme.NuvioSurfaceElevated
import com.zuuvio.app.ui.theme.NuvioTextPrimary
import com.zuuvio.app.ui.theme.NuvioTextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    activeProfile: UserProfile,
    addonsCount: Int,
    settings: AppSettings,
    statusMessage: String?,
    exportedBackupJson: String?,
    onSaveSettings: (AppSettings) -> Unit,
    onOpenProfiles: () -> Unit,
    onOpenAddons: () -> Unit,
    onClearHistory: () -> Unit,
    onClearImageCache: (Context) -> Unit,
    onExportBackup: () -> Unit,
    onDismissExportedBackup: () -> Unit,
    onImportBackup: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var showKeysDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(NuvioBg)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = NuvioTextPrimary
            )
        }

        if (!statusMessage.isNullOrBlank()) {
            item {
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

        // Profile & Extensions Group
        item {
            SettingsGroup(header = "ACCOUNT & EXTENSIONS") {
                SettingsActionRow(
                    icon = Icons.Default.Palette,
                    iconBg = Color(activeProfile.accentColorHex),
                    title = "${activeProfile.avatarEmoji} ${activeProfile.name}",
                    subtitle = if (activeProfile.isKids) "Kids profile • Switch or manage" else "Switch or manage household profiles",
                    onClick = onOpenProfiles
                )
                SettingsDivider()
                SettingsActionRow(
                    icon = Icons.Default.Extension,
                    iconBg = Color(0xFF5E5CE6),
                    title = "Addons & Extensions",
                    subtitle = "$addonsCount installed Stremio / stream manifests",
                    onClick = onOpenAddons
                )
            }
        }

        // Appearance & Layout Group
        item {
            SettingsGroup(header = "APPEARANCE") {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        IconSquare(Icons.Default.Palette, Color(0xFFBF5AF2))
                        Text("Theme Accent", style = MaterialTheme.typography.titleMedium, color = NuvioTextPrimary)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AccentPreset.entries.forEach { preset ->
                            val selected = settings.accentPreset == preset
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Color(preset.colorHex))
                                    .border(
                                        width = if (selected) 2.5.dp else 0.dp,
                                        color = Color.White,
                                        shape = CircleShape
                                    )
                                    .clickable { onSaveSettings(settings.copy(accentPreset = preset)) }
                            )
                        }
                    }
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
                SettingsDivider()
                SettingsToggleRow(
                    title = "Hero Spotlight Carousel",
                    subtitle = "Full-bleed auto-scrolling featured banner",
                    checked = settings.showHeroBanner,
                    onCheckedChange = { onSaveSettings(settings.copy(showHeroBanner = it)) }
                )
                SettingsDivider()
                SettingsToggleRow(
                    title = "Poster Rating Badges",
                    subtitle = "Display IMDb/TMDB scores on artwork",
                    checked = settings.showRatingBadges,
                    onCheckedChange = { onSaveSettings(settings.copy(showRatingBadges = it)) }
                )
                SettingsDivider()
                SettingsToggleRow(
                    title = "Glass & Blur Overlays",
                    subtitle = "Translucent floating bar & atmospheric fades",
                    checked = settings.enableBlurEffects,
                    onCheckedChange = { onSaveSettings(settings.copy(enableBlurEffects = it)) }
                )
            }
        }

        // Playback & Video Player Group
        item {
            SettingsGroup(header = "PLAYBACK") {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        IconSquare(Icons.Default.PlayCircle, Color(0xFF0A84FF))
                        Text("Stream & Player Preferences", style = MaterialTheme.typography.titleMedium, color = NuvioTextPrimary)
                    }
                    Text("Preferred Quality", style = MaterialTheme.typography.labelMedium, color = NuvioTextSecondary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Auto", "4K", "1080p", "720p").forEach { quality ->
                            FilterChip(
                                selected = settings.preferredQuality.equals(quality, ignoreCase = true),
                                onClick = { onSaveSettings(settings.copy(preferredQuality = quality)) },
                                shape = CircleShape,
                                label = { Text(quality) }
                            )
                        }
                    }
                    Text("Preferred Audio", style = MaterialTheme.typography.labelMedium, color = NuvioTextSecondary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("eng" to "English", "hin" to "Hindi", "jpn" to "Japanese", "spa" to "Spanish").forEach { (code, label) ->
                            FilterChip(
                                selected = settings.preferredAudioLang == code,
                                onClick = { onSaveSettings(settings.copy(preferredAudioLang = code)) },
                                shape = CircleShape,
                                label = { Text(label) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(10, 15, 30).forEach { sec ->
                            FilterChip(
                                selected = settings.seekIntervalSeconds == sec,
                                onClick = { onSaveSettings(settings.copy(seekIntervalSeconds = sec)) },
                                shape = CircleShape,
                                label = { Text("Seek ${sec}s") }
                            )
                        }
                    }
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
                }
                SettingsDivider()
                SettingsToggleRow(
                    title = "Hardware Acceleration",
                    subtitle = "Use MediaCodec hardware video decoding",
                    checked = settings.hardwareAcceleration,
                    onCheckedChange = { onSaveSettings(settings.copy(hardwareAcceleration = it)) }
                )
                SettingsDivider()
                SettingsToggleRow(
                    title = "Auto-Play Next Episode",
                    subtitle = "Automatically queue next episode",
                    checked = settings.autoPlayNextEpisode,
                    onCheckedChange = { onSaveSettings(settings.copy(autoPlayNextEpisode = it)) }
                )
                SettingsDivider()
                SettingsToggleRow(
                    title = "Auto-Skip Intro Button",
                    subtitle = "Show quick Skip Intro overlay",
                    checked = settings.autoSkipIntro,
                    onCheckedChange = { onSaveSettings(settings.copy(autoSkipIntro = it)) }
                )
                SettingsDivider()
                SettingsToggleRow(
                    title = "Picture-in-Picture (PiP)",
                    subtitle = "Mini floating player mode",
                    checked = settings.enablePip,
                    onCheckedChange = { onSaveSettings(settings.copy(enablePip = it)) }
                )
                SettingsDivider()
                SettingsToggleRow(
                    title = "External Player Default",
                    subtitle = "Open streams directly in VLC / MX Player",
                    checked = settings.useExternalPlayer,
                    onCheckedChange = { onSaveSettings(settings.copy(useExternalPlayer = it)) }
                )
            }
        }

        // Subtitles Group
        item {
            SettingsGroup(header = "SUBTITLES") {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        IconSquare(Icons.Default.Subtitles, Color(0xFF30D158))
                        Text("Subtitle Styling & Language", style = MaterialTheme.typography.titleMedium, color = NuvioTextPrimary)
                    }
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
                    Text("Size: ${settings.subtitleFontSizeSp.toInt()} sp", style = MaterialTheme.typography.labelMedium, color = NuvioTextSecondary)
                    Slider(
                        value = settings.subtitleFontSizeSp,
                        onValueChange = { onSaveSettings(settings.copy(subtitleFontSizeSp = it)) },
                        valueRange = 12f..30f
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SubtitleColorPreset.entries.forEach { colorPreset ->
                            FilterChip(
                                selected = settings.subtitleColorPreset == colorPreset,
                                onClick = { onSaveSettings(settings.copy(subtitleColorPreset = colorPreset)) },
                                shape = CircleShape,
                                label = { Text(colorPreset.label) }
                            )
                        }
                    }
                    Text("Background Opacity: ${(settings.subtitleBgOpacity * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = NuvioTextSecondary)
                    Slider(
                        value = settings.subtitleBgOpacity,
                        onValueChange = { onSaveSettings(settings.copy(subtitleBgOpacity = it)) },
                        valueRange = 0f..1f
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Delay: ${settings.subtitleDelayMs} ms", style = MaterialTheme.typography.labelMedium, color = NuvioTextSecondary, modifier = Modifier.weight(1f))
                        OutlinedButton(onClick = { onSaveSettings(settings.copy(subtitleDelayMs = settings.subtitleDelayMs - 500L)) }) { Text("-0.5s") }
                        OutlinedButton(onClick = { onSaveSettings(settings.copy(subtitleDelayMs = 0L)) }) { Text("0") }
                        OutlinedButton(onClick = { onSaveSettings(settings.copy(subtitleDelayMs = settings.subtitleDelayMs + 500L)) }) { Text("+0.5s") }
                    }
                }
            }
        }

        // Metadata, Catalogs & Tracking Sync Group
        item {
            SettingsGroup(header = "METADATA & TRACKING SYNC") {
                SettingsActionRow(
                    icon = Icons.Default.Key,
                    iconBg = Color(0xFFFF9F0A),
                    title = "TMDB, Trakt & SIMKL Keys",
                    subtitle = if (settings.tmdbApiKey.isBlank()) "Tap to configure API keys" else "TMDB key configured",
                    onClick = { showKeysDialog = true }
                )
                SettingsDivider()
                SettingsToggleRow(
                    title = "TMDB Auto-Enrichment",
                    subtitle = "Fill missing artwork, cast & trailers via TMDB",
                    checked = settings.tmdbAutoEnrich,
                    onCheckedChange = { onSaveSettings(settings.copy(tmdbAutoEnrich = it)) }
                )
                SettingsDivider()
                SettingsToggleRow(
                    title = "Trakt & SIMKL Auto-Scrobble",
                    subtitle = "Sync watch status automatically when enabled",
                    checked = settings.traktSyncEnabled || settings.simklSyncEnabled,
                    onCheckedChange = {
                        onSaveSettings(settings.copy(traktSyncEnabled = it, simklSyncEnabled = it, autoScrobble = it))
                    }
                )
                SettingsDivider()
                SettingsToggleRow(
                    title = "Kids-Safe Genre Filter",
                    subtitle = "Filter mature genres from Home & Search",
                    checked = settings.kidsSafeFilter,
                    onCheckedChange = { onSaveSettings(settings.copy(kidsSafeFilter = it)) }
                )
                SettingsDivider()
                SettingsToggleRow(
                    title = "Demo Showcase Fallback",
                    subtitle = "Show open-source test films when offline",
                    checked = settings.showDemoFallback,
                    onCheckedChange = { onSaveSettings(settings.copy(showDemoFallback = it)) }
                )
            }
        }

        // Storage & Backup Group
        item {
            SettingsGroup(header = "STORAGE & BACKUP") {
                SettingsActionRow(
                    icon = Icons.Default.Backup,
                    iconBg = Color(0xFF64D2FF),
                    title = "Export Backup (JSON)",
                    subtitle = "Copy profiles, addons, library & settings",
                    onClick = onExportBackup
                )
                SettingsDivider()
                SettingsActionRow(
                    icon = Icons.Default.Restore,
                    iconBg = Color(0xFF32D74B),
                    title = "Restore Backup (JSON)",
                    subtitle = "Import previously exported Zuuvio JSON",
                    onClick = { showImportDialog = true }
                )
                SettingsDivider()
                SettingsActionRow(
                    icon = Icons.Default.CleaningServices,
                    iconBg = Color(0xFFFF9F0A),
                    title = "Clear Image Cache",
                    subtitle = "Free cached posters and backdrops",
                    onClick = { onClearImageCache(context) }
                )
                SettingsDivider()
                SettingsActionRow(
                    icon = Icons.Default.DeleteSweep,
                    iconBg = Color(0xFFFF453A),
                    title = "Clear Watch History",
                    subtitle = "Reset Continue Watching for ${activeProfile.name}",
                    onClick = onClearHistory
                )
            }
        }
    }

    if (showKeysDialog) {
        var tmdbKey by remember(settings.tmdbApiKey) { mutableStateOf(settings.tmdbApiKey) }
        var traktId by remember(settings.traktClientId) { mutableStateOf(settings.traktClientId) }
        var simklId by remember(settings.simklClientId) { mutableStateOf(settings.simklClientId) }

        AlertDialog(
            onDismissRequest = { showKeysDialog = false },
            title = { Text("Metadata & Sync Keys") },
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
                        text = "Copy this JSON to save your profiles, addons, library, and settings:",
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
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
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
}

@Composable
private fun SettingsGroup(
    header: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = header,
            fontSize = 11.sp,
            letterSpacing = 1.sp,
            fontWeight = FontWeight.SemiBold,
            color = NuvioTextSecondary,
            modifier = Modifier.padding(horizontal = 6.dp)
        )
        Surface(
            color = NuvioSurface,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(0.75.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(18.dp))
        ) {
            Column(content = content)
        }
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        color = Color.White.copy(alpha = 0.06f),
        thickness = 0.5.dp,
        modifier = Modifier.padding(horizontal = 14.dp)
    )
}

@Composable
private fun IconSquare(icon: ImageVector, bgColor: Color) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(bgColor.copy(alpha = 0.2f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = bgColor, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    iconBg: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        IconSquare(icon, iconBg)
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = NuvioTextPrimary)
            Text(text = subtitle, style = MaterialTheme.typography.labelMedium, color = NuvioTextSecondary)
        }
        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = NuvioTextSecondary)
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = NuvioTextPrimary)
            Text(text = subtitle, style = MaterialTheme.typography.labelMedium, color = NuvioTextSecondary)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
