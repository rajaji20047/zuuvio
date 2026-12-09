package com.nuvio.clone.ui.screens

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.MovieFilter
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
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
import com.nuvio.clone.model.AccentPreset
import com.nuvio.clone.model.AppSettings
import com.nuvio.clone.model.CardStyle
import com.nuvio.clone.model.SubtitleColorPreset
import com.nuvio.clone.model.UserProfile
import com.nuvio.clone.ui.theme.NuvioBg
import com.nuvio.clone.ui.theme.NuvioSecondary
import com.nuvio.clone.ui.theme.NuvioSurface
import com.nuvio.clone.ui.theme.NuvioSurfaceElevated
import com.nuvio.clone.ui.theme.NuvioTextPrimary
import com.nuvio.clone.ui.theme.NuvioTextSecondary

private enum class SettingsCategory(val label: String) {
    ALL("All"),
    APPEARANCE("Appearance"),
    PLAYBACK("Playback"),
    SUBTITLES("Subtitles"),
    CATALOGS("Catalogs"),
    SYNC("Sync"),
    BACKUP("Storage & Backup")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    activeProfile: UserProfile,
    settings: AppSettings,
    statusMessage: String?,
    exportedBackupJson: String?,
    onSaveSettings: (AppSettings) -> Unit,
    onOpenProfiles: () -> Unit,
    onClearHistory: () -> Unit,
    onClearImageCache: (Context) -> Unit,
    onExportBackup: () -> Unit,
    onDismissExportedBackup: () -> Unit,
    onImportBackup: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var selectedCategory by remember { mutableStateOf(SettingsCategory.ALL) }
    var tmdbKey by remember(settings.tmdbApiKey) { mutableStateOf(settings.tmdbApiKey) }
    var traktId by remember(settings.traktClientId) { mutableStateOf(settings.traktClientId) }
    var simklId by remember(settings.simklClientId) { mutableStateOf(settings.simklClientId) }
    var showImportDialog by remember { mutableStateOf(false) }

    fun showSection(cat: SettingsCategory): Boolean =
        selectedCategory == SettingsCategory.ALL || selectedCategory == cat

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(NuvioBg)
            .statusBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineMedium,
                color = NuvioTextPrimary
            )
        }

        if (!statusMessage.isNullOrBlank()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(10.dp),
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

        // Category filter chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(SettingsCategory.entries) { category ->
                    FilterChip(
                        selected = selectedCategory == category,
                        onClick = { selectedCategory = category },
                        label = { Text(category.label) }
                    )
                }
            }
        }

        // Active Profile Banner
        item {
            Surface(color = NuvioSurface, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "${activeProfile.avatarEmoji} ${activeProfile.name}",
                            style = MaterialTheme.typography.titleMedium,
                            color = NuvioTextPrimary
                        )
                        Text(
                            text = if (activeProfile.isKids) "Kids profile active" else "Switch or create household profiles",
                            style = MaterialTheme.typography.labelMedium,
                            color = NuvioTextSecondary
                        )
                    }
                    OutlinedButton(onClick = onOpenProfiles) {
                        Text("Profiles")
                    }
                }
            }
        }

        // 1. Appearance & Home Layout
        if (showSection(SettingsCategory.APPEARANCE)) {
            item {
                SettingsCard(title = "Appearance & Home Layout", icon = Icons.Default.Palette) {
                    Text("Theme Accent Color", style = MaterialTheme.typography.labelMedium, color = NuvioTextSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AccentPreset.entries.forEach { preset ->
                            val selected = settings.accentPreset == preset
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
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

                    Text("Home Row Card Style", style = MaterialTheme.typography.labelMedium, color = NuvioTextSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CardStyle.entries.forEach { style ->
                            FilterChip(
                                selected = settings.cardStyle == style,
                                onClick = { onSaveSettings(settings.copy(cardStyle = style)) },
                                label = { Text(style.label) }
                            )
                        }
                    }

                    SettingsSwitchRow(
                        title = "Show Hero Spotlight Banner",
                        subtitle = "Featured title banner at the top of Home",
                        checked = settings.showHeroBanner,
                        onCheckedChange = { onSaveSettings(settings.copy(showHeroBanner = it)) }
                    )
                    SettingsSwitchRow(
                        title = "Show Rating Badges",
                        subtitle = "Display IMDb/TMDB star scores on posters",
                        checked = settings.showRatingBadges,
                        onCheckedChange = { onSaveSettings(settings.copy(showRatingBadges = it)) }
                    )
                    SettingsSwitchRow(
                        title = "Glass & Blur Effects",
                        subtitle = "Translucent overlays and atmospheric gradients",
                        checked = settings.enableBlurEffects,
                        onCheckedChange = { onSaveSettings(settings.copy(enableBlurEffects = it)) }
                    )
                }
            }
        }

        // 2. Playback & Video Player
        if (showSection(SettingsCategory.PLAYBACK)) {
            item {
                SettingsCard(title = "Playback & Video Player", icon = Icons.Default.PlayCircle) {
                    Text("Preferred Stream Quality", style = MaterialTheme.typography.labelMedium, color = NuvioTextSecondary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Auto", "4K", "1080p", "720p").forEach { quality ->
                            FilterChip(
                                selected = settings.preferredQuality.equals(quality, ignoreCase = true),
                                onClick = { onSaveSettings(settings.copy(preferredQuality = quality)) },
                                label = { Text(quality) }
                            )
                        }
                    }

                    Text("Preferred Audio Language", style = MaterialTheme.typography.labelMedium, color = NuvioTextSecondary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("eng" to "English", "hin" to "Hindi", "jpn" to "Japanese", "spa" to "Spanish").forEach { (code, label) ->
                            FilterChip(
                                selected = settings.preferredAudioLang == code,
                                onClick = { onSaveSettings(settings.copy(preferredAudioLang = code)) },
                                label = { Text(label) }
                            )
                        }
                    }

                    Text("Seek Interval", style = MaterialTheme.typography.labelMedium, color = NuvioTextSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(10, 15, 30).forEach { sec ->
                            FilterChip(
                                selected = settings.seekIntervalSeconds == sec,
                                onClick = { onSaveSettings(settings.copy(seekIntervalSeconds = sec)) },
                                label = { Text("${sec}s") }
                            )
                        }
                    }

                    Text("Default Playback Speed", style = MaterialTheme.typography.labelMedium, color = NuvioTextSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0.75f, 1.0f, 1.25f, 1.5f).forEach { speed ->
                            FilterChip(
                                selected = settings.defaultPlaybackSpeed == speed,
                                onClick = { onSaveSettings(settings.copy(defaultPlaybackSpeed = speed)) },
                                label = { Text("${speed}x") }
                            )
                        }
                    }

                    SettingsSwitchRow(
                        title = "Hardware Acceleration",
                        subtitle = "Prefer MediaCodec hardware video decoding",
                        checked = settings.hardwareAcceleration,
                        onCheckedChange = { onSaveSettings(settings.copy(hardwareAcceleration = it)) }
                    )
                    SettingsSwitchRow(
                        title = "Auto-Play Next Episode",
                        subtitle = "Automatically queue the next episode",
                        checked = settings.autoPlayNextEpisode,
                        onCheckedChange = { onSaveSettings(settings.copy(autoPlayNextEpisode = it)) }
                    )
                    SettingsSwitchRow(
                        title = "Auto-Skip Intro Button",
                        subtitle = "Show quick Skip Intro overlay in player",
                        checked = settings.autoSkipIntro,
                        onCheckedChange = { onSaveSettings(settings.copy(autoSkipIntro = it)) }
                    )
                    SettingsSwitchRow(
                        title = "Picture-in-Picture (PiP)",
                        subtitle = "Show PiP mini-player button in video controls",
                        checked = settings.enablePip,
                        onCheckedChange = { onSaveSettings(settings.copy(enablePip = it)) }
                    )
                    SettingsSwitchRow(
                        title = "Open in External Player",
                        subtitle = "Launch streams with VLC / MX Player by default",
                        checked = settings.useExternalPlayer,
                        onCheckedChange = { onSaveSettings(settings.copy(useExternalPlayer = it)) }
                    )
                }
            }
        }

        // 3. Subtitles
        if (showSection(SettingsCategory.SUBTITLES)) {
            item {
                SettingsCard(title = "Subtitles", icon = Icons.Default.Subtitles) {
                    Text("Default Subtitle Language", style = MaterialTheme.typography.labelMedium, color = NuvioTextSecondary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("off" to "Off / Addon Override", "eng" to "English", "hin" to "Hindi", "spa" to "Spanish").forEach { (code, label) ->
                            FilterChip(
                                selected = settings.preferredSubtitleLang == code,
                                onClick = { onSaveSettings(settings.copy(preferredSubtitleLang = code)) },
                                label = { Text(label) }
                            )
                        }
                    }

                    Text("Font Size: ${settings.subtitleFontSizeSp.toInt()} sp", style = MaterialTheme.typography.bodyMedium, color = NuvioTextSecondary)
                    Slider(
                        value = settings.subtitleFontSizeSp,
                        onValueChange = { onSaveSettings(settings.copy(subtitleFontSizeSp = it)) },
                        valueRange = 12f..30f
                    )

                    Text("Subtitle Text Color", style = MaterialTheme.typography.labelMedium, color = NuvioTextSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SubtitleColorPreset.entries.forEach { colorPreset ->
                            FilterChip(
                                selected = settings.subtitleColorPreset == colorPreset,
                                onClick = { onSaveSettings(settings.copy(subtitleColorPreset = colorPreset)) },
                                label = { Text(colorPreset.label) }
                            )
                        }
                    }

                    Text("Background Opacity: ${(settings.subtitleBgOpacity * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium, color = NuvioTextSecondary)
                    Slider(
                        value = settings.subtitleBgOpacity,
                        onValueChange = { onSaveSettings(settings.copy(subtitleBgOpacity = it)) },
                        valueRange = 0f..1f
                    )

                    Text("Default Subtitle Delay: ${settings.subtitleDelayMs} ms", style = MaterialTheme.typography.bodyMedium, color = NuvioTextSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { onSaveSettings(settings.copy(subtitleDelayMs = settings.subtitleDelayMs - 500L)) }) { Text("-0.5s") }
                        OutlinedButton(onClick = { onSaveSettings(settings.copy(subtitleDelayMs = 0L)) }) { Text("Reset") }
                        OutlinedButton(onClick = { onSaveSettings(settings.copy(subtitleDelayMs = settings.subtitleDelayMs + 500L)) }) { Text("+0.5s") }
                    }
                }
            }
        }

        // 4. Catalogs & TMDB Enrichment
        if (showSection(SettingsCategory.CATALOGS)) {
            item {
                SettingsCard(title = "Catalogs & TMDB Enrichment", icon = Icons.Default.MovieFilter) {
                    SettingsSwitchRow(
                        title = "TMDB Auto-Enrichment",
                        subtitle = "Fill missing artwork, cast & trailers from TMDB",
                        checked = settings.tmdbAutoEnrich,
                        onCheckedChange = { onSaveSettings(settings.copy(tmdbAutoEnrich = it)) }
                    )
                    SettingsSwitchRow(
                        title = "Show Demo Showcase Fallback",
                        subtitle = "Show open-source test films if offline or empty",
                        checked = settings.showDemoFallback,
                        onCheckedChange = { onSaveSettings(settings.copy(showDemoFallback = it)) }
                    )
                    SettingsSwitchRow(
                        title = "Kids-Safe Genre Filter",
                        subtitle = "Hide Horror/Crime/Thriller titles from catalogs",
                        checked = settings.kidsSafeFilter,
                        onCheckedChange = { onSaveSettings(settings.copy(kidsSafeFilter = it)) }
                    )

                    OutlinedTextField(
                        value = tmdbKey,
                        onValueChange = { tmdbKey = it },
                        label = { Text("TMDB API Key (v3)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { onSaveSettings(settings.copy(tmdbApiKey = tmdbKey.trim())) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Save TMDB Key")
                    }
                }
            }
        }

        // 5. Trakt & SIMKL Sync
        if (showSection(SettingsCategory.SYNC)) {
            item {
                SettingsCard(title = "Trakt & SIMKL Sync", icon = Icons.Default.CloudSync) {
                    SettingsSwitchRow(
                        title = "Enable Trakt Integration",
                        subtitle = "Sync watchlist & watched status with Trakt",
                        checked = settings.traktSyncEnabled,
                        onCheckedChange = { onSaveSettings(settings.copy(traktSyncEnabled = it)) }
                    )
                    OutlinedTextField(
                        value = traktId,
                        onValueChange = { traktId = it },
                        label = { Text("Trakt Client ID") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    SettingsSwitchRow(
                        title = "Enable SIMKL Integration",
                        subtitle = "Sync movies, series & anime tracking via SIMKL",
                        checked = settings.simklSyncEnabled,
                        onCheckedChange = { onSaveSettings(settings.copy(simklSyncEnabled = it)) }
                    )
                    OutlinedTextField(
                        value = simklId,
                        onValueChange = { simklId = it },
                        label = { Text("SIMKL Client ID") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    SettingsSwitchRow(
                        title = "Auto-Scrobble Playback",
                        subtitle = "Automatically mark progress when watching",
                        checked = settings.autoScrobble,
                        onCheckedChange = { onSaveSettings(settings.copy(autoScrobble = it)) }
                    )

                    Button(
                        onClick = {
                            onSaveSettings(
                                settings.copy(
                                    traktClientId = traktId.trim(),
                                    simklClientId = simklId.trim()
                                )
                            )
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Save Sync Keys")
                    }
                }
            }
        }

        // 6. Storage & Backup
        if (showSection(SettingsCategory.BACKUP)) {
            item {
                SettingsCard(title = "Storage, Cache & Backup", icon = Icons.Default.Backup) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = onExportBackup,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Backup, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Export JSON")
                        }
                        OutlinedButton(
                            onClick = { showImportDialog = true },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Import JSON")
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { onClearImageCache(context) },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.CleaningServices, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Clear Cache")
                        }
                        OutlinedButton(
                            onClick = onClearHistory,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Clear History")
                        }
                    }
                }
            }
        }
    }

    if (exportedBackupJson != null) {
        AlertDialog(
            onDismissRequest = onDismissExportedBackup,
            title = { Text("Nuvio Backup JSON") },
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
private fun SettingsCard(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit
) {
    Surface(
        color = NuvioSurface,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = NuvioTextPrimary
                )
            }
            content()
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium, color = NuvioTextPrimary)
            Text(text = subtitle, style = MaterialTheme.typography.labelMedium, color = NuvioTextSecondary)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
