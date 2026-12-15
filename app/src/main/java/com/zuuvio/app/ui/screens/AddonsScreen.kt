package com.zuuvio.app.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Cookie
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zuuvio.app.model.CsPluginInfo
import com.zuuvio.app.model.InstalledAddon
import com.zuuvio.app.model.InstalledCsRepo
import com.zuuvio.app.model.InstalledNuvioRepo
import com.zuuvio.app.model.NuvioScraperInfo
import com.zuuvio.app.nuvio.NuvioHost
import com.zuuvio.app.ui.components.TagBadge
import com.zuuvio.app.ui.components.nuvioTopSafePadding
import com.zuuvio.app.ui.components.rememberNuvioSafeBottomPadding
import com.zuuvio.app.ui.theme.NuvioBg
import com.zuuvio.app.ui.theme.NuvioSecondary
import com.zuuvio.app.ui.theme.NuvioSurface
import com.zuuvio.app.ui.theme.NuvioSurfaceElevated
import com.zuuvio.app.ui.theme.NuvioTextPrimary
import com.zuuvio.app.ui.theme.NuvioTextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddonsScreen(
    addons: List<InstalledAddon>,
    statusMessage: String?,
    onBack: () -> Unit,
    onInstallAddon: (String) -> Unit,
    onToggleAddon: (manifestUrl: String, enabled: Boolean) -> Unit,
    onRemoveAddon: (manifestUrl: String) -> Unit,
    csRepos: List<InstalledCsRepo> = emptyList(),
    csPluginsByRepo: Map<String, List<CsPluginInfo>> = emptyMap(),
    installedCsIds: Set<String> = emptySet(),
    nuvioRepos: List<InstalledNuvioRepo> = emptyList(),
    nuvioScrapersByRepo: Map<String, List<NuvioScraperInfo>> = emptyMap(),
    installedNuvioIds: Set<String> = emptySet(),
    onInstallCsRepo: (String) -> Unit = {},
    onLoadCsRepoPlugins: (InstalledCsRepo) -> Unit = {},
    onRemoveCsRepo: (String) -> Unit = {},
    onInstallCsPlugin: (CsPluginInfo, String) -> Unit = { _, _ -> },
    onUninstallCsPlugin: (CsPluginInfo, String) -> Unit = { _, _ -> },
    onInstallNuvioRepo: (String) -> Unit = {},
    onLoadNuvioRepoScrapers: (InstalledNuvioRepo) -> Unit = {},
    onRemoveNuvioRepo: (String) -> Unit = {},
    onInstallNuvioScraper: (NuvioScraperInfo, String) -> Unit = { _, _ -> },
    onUninstallNuvioScraper: (NuvioScraperInfo, String) -> Unit = { _, _ -> },
    onClearCloudflareCookies: () -> Unit = {}
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0=Stremio, 1=CloudStream, 2=Nuvio JS
    var urlInput by remember { mutableStateOf("") }
    var expandedCsRepos by remember { mutableStateOf(setOf<String>()) }
    var expandedNuvioRepos by remember { mutableStateOf(setOf<String>()) }

    fun repoTag(url: String): String = Integer.toHexString(url.lowercase().hashCode())

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .nuvioTopSafePadding()
            .padding(start = 20.dp, top = 14.dp, end = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    color = com.zuuvio.app.ui.theme.NuvioSurface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.12f)),
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onBack)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = NuvioTextPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Text(
                    text = "Sources & Extensions",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = NuvioTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (selectedTab == 1 || selectedTab == 2) {
                TextButton(onClick = onClearCloudflareCookies) {
                    Icon(Icons.Rounded.Cookie, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Clear CF", fontSize = 12.sp)
                }
            }
        }

        // Source Engine Tabs
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0; urlInput = "" },
                shape = CircleShape,
                leadingIcon = { Icon(Icons.Default.Extension, null, modifier = Modifier.size(16.dp)) },
                label = { Text("Stremio (${addons.size})") }
            )
            FilterChip(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1; urlInput = "" },
                shape = CircleShape,
                leadingIcon = { Icon(Icons.Rounded.Storage, null, modifier = Modifier.size(16.dp)) },
                label = { Text("CS3 (${installedCsIds.size})") }
            )
            FilterChip(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2; urlInput = "" },
                shape = CircleShape,
                leadingIcon = { Icon(Icons.Rounded.Code, null, modifier = Modifier.size(16.dp)) },
                label = { Text("Nuvio JS (${installedNuvioIds.size})") }
            )
        }

        Text(
            text = when (selectedTab) {
                0 -> "Connect Stremio HTTP manifests (supports catalog, meta, stream, P2P infoHash torrents & subtitles)."
                1 -> "Add CloudStream repositories (URL, cloudstreamrepo://, or short code) and install .cs3 movie/series plugins."
                else -> "Add Nuvio plugin repositories (manifest.json, GitHub, Codeberg, or nuvio://) running sandboxed in QuickJS."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = NuvioTextSecondary
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = urlInput,
                onValueChange = { urlInput = it },
                placeholder = {
                    Text(
                        when (selectedTab) {
                            0 -> "https://.../manifest.json"
                            1 -> "cloudstreamrepo://... or repo URL / shortcode"
                            else -> "GitHub / Codeberg repo or manifest.json"
                        }
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = {
                    val v = urlInput.trim()
                    if (v.isNotBlank()) {
                        when (selectedTab) {
                            0 -> onInstallAddon(v)
                            1 -> onInstallCsRepo(v)
                            2 -> onInstallNuvioRepo(v)
                        }
                        urlInput = ""
                    }
                },
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text("Add")
            }
        }

        if (!statusMessage.isNullOrBlank()) {
            Surface(
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                shape = RoundedCornerShape(12.dp),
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

        LazyColumn(
            contentPadding = PaddingValues(bottom = rememberNuvioSafeBottomPadding(24.dp)),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (selectedTab) {
                0 -> {
                    items(addons, key = { it.manifestUrl }) { addon ->
                        Surface(
                            color = NuvioSurface,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(0.75.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.Extension, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Column {
                                            Text(
                                                text = "${addon.manifest.name} (v${addon.manifest.version})",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = NuvioTextPrimary
                                            )
                                            Text(
                                                text = addon.manifestUrl,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = NuvioTextSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Switch(
                                        checked = addon.enabled,
                                        onCheckedChange = { onToggleAddon(addon.manifestUrl, it) }
                                    )
                                    IconButton(onClick = { onRemoveAddon(addon.manifestUrl) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Remove", tint = NuvioTextSecondary)
                                    }
                                }

                                if (addon.manifest.description.isNotBlank()) {
                                    Text(
                                        text = addon.manifest.description,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = NuvioTextSecondary
                                    )
                                }

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    addon.manifest.resourceNames().forEach { res ->
                                        TagBadge(res.uppercase())
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    if (csRepos.isEmpty()) {
                        item {
                            EmptySourcesCard("No CloudStream repositories added yet. Paste a CloudStream repository link or shortcode above.")
                        }
                    } else {
                        items(csRepos, key = { it.url }) { repo ->
                            val isExpanded = repo.url in expandedCsRepos
                            val plugins = csPluginsByRepo[repo.url].orEmpty()
                            val rTag = repoTag(repo.url)

                            Surface(
                                color = NuvioSurface,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.08f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                expandedCsRepos = if (isExpanded) expandedCsRepos - repo.url else {
                                                    if (plugins.isEmpty()) onLoadCsRepoPlugins(repo)
                                                    expandedCsRepos + repo.url
                                                }
                                            },
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(repo.name, style = MaterialTheme.typography.titleMedium, color = NuvioTextPrimary)
                                            if (repo.description.isNotBlank()) {
                                                Text(repo.description, style = MaterialTheme.typography.labelMedium, color = NuvioTextSecondary, maxLines = 2)
                                            }
                                            Text("${plugins.size} plugins loaded", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(onClick = { onRemoveCsRepo(repo.url) }) {
                                                Icon(Icons.Default.Delete, contentDescription = "Remove Repo", tint = NuvioTextSecondary)
                                            }
                                            Icon(
                                                imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                                contentDescription = null,
                                                tint = NuvioTextSecondary
                                            )
                                        }
                                    }

                                    if (isExpanded) {
                                        if (plugins.isEmpty()) {
                                            OutlinedButton(onClick = { onLoadCsRepoPlugins(repo) }) {
                                                Text("Load Plugins")
                                            }
                                        } else {
                                            plugins.forEach { plugin ->
                                                val rawKey = plugin.internalName.ifBlank { plugin.name }
                                                val safeKey = rawKey.trim().replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "plugin" }
                                                val isInstalled = "$rawKey@$rTag" in installedCsIds || "$safeKey@$rTag" in installedCsIds
                                                Surface(
                                                    color = NuvioSurfaceElevated,
                                                    shape = RoundedCornerShape(12.dp),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(10.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.SpaceBetween
                                                    ) {
                                                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                                            Text(
                                                                text = "${plugin.name} v${plugin.version}",
                                                                style = MaterialTheme.typography.bodyMedium,
                                                                fontWeight = FontWeight.SemiBold,
                                                                color = NuvioTextPrimary
                                                            )
                                                            val meta = listOfNotNull(
                                                                plugin.language.takeIf { it.isNotBlank() },
                                                                plugin.types.take(3).joinToString(", ").takeIf { it.isNotBlank() }
                                                            ).joinToString(" • ")
                                                            if (meta.isNotBlank()) {
                                                                Text(meta, style = MaterialTheme.typography.labelMedium, color = NuvioTextSecondary)
                                                            }
                                                        }
                                                        if (isInstalled) {
                                                            OutlinedButton(onClick = { onUninstallCsPlugin(plugin, repo.url) }) {
                                                                Text("Uninstall", fontSize = 12.sp)
                                                            }
                                                        } else {
                                                            Button(onClick = { onInstallCsPlugin(plugin, repo.url) }) {
                                                                Icon(Icons.Rounded.Download, null, modifier = Modifier.size(15.dp))
                                                                Spacer(Modifier.width(4.dp))
                                                                Text("Install", fontSize = 12.sp)
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    if (nuvioRepos.isEmpty()) {
                        item {
                            EmptySourcesCard("No Nuvio JS repositories added yet. Paste a Nuvio manifest.json or GitHub repo link above.")
                        }
                    } else {
                        items(nuvioRepos, key = { it.url }) { repo ->
                            val isExpanded = repo.url in expandedNuvioRepos
                            val scrapers = nuvioScrapersByRepo[repo.url].orEmpty()
                            val rTag = repoTag(repo.url)

                            Surface(
                                color = NuvioSurface,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.08f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                expandedNuvioRepos = if (isExpanded) expandedNuvioRepos - repo.url else {
                                                    if (scrapers.isEmpty()) onLoadNuvioRepoScrapers(repo)
                                                    expandedNuvioRepos + repo.url
                                                }
                                            },
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(repo.name, style = MaterialTheme.typography.titleMedium, color = NuvioTextPrimary)
                                            if (repo.description.isNotBlank()) {
                                                Text(repo.description, style = MaterialTheme.typography.labelMedium, color = NuvioTextSecondary, maxLines = 2)
                                            }
                                            Text("${scrapers.size} JS scrapers", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(onClick = { onRemoveNuvioRepo(repo.url) }) {
                                                Icon(Icons.Default.Delete, contentDescription = "Remove Repo", tint = NuvioTextSecondary)
                                            }
                                            Icon(
                                                imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                                contentDescription = null,
                                                tint = NuvioTextSecondary
                                            )
                                        }
                                    }

                                    if (isExpanded) {
                                        if (scrapers.isEmpty()) {
                                            OutlinedButton(onClick = { onLoadNuvioRepoScrapers(repo) }) {
                                                Text("Load Scrapers")
                                            }
                                        } else {
                                            scrapers.forEach { scraper ->
                                                val keyId = "${NuvioHost.safe(scraper.id)}@$rTag"
                                                val isInstalled = keyId in installedNuvioIds
                                                Surface(
                                                    color = NuvioSurfaceElevated,
                                                    shape = RoundedCornerShape(12.dp),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(10.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.SpaceBetween
                                                    ) {
                                                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                                            Text(
                                                                text = "${scraper.name} v${scraper.version}",
                                                                style = MaterialTheme.typography.bodyMedium,
                                                                fontWeight = FontWeight.SemiBold,
                                                                color = NuvioTextPrimary
                                                            )
                                                            val meta = listOfNotNull(
                                                                scraper.languages.joinToString(", ").takeIf { it.isNotBlank() },
                                                                scraper.types.joinToString(", ").takeIf { it.isNotBlank() }
                                                            ).joinToString(" • ")
                                                            if (meta.isNotBlank()) {
                                                                Text(meta, style = MaterialTheme.typography.labelMedium, color = NuvioTextSecondary)
                                                            }
                                                        }
                                                        if (isInstalled) {
                                                            OutlinedButton(onClick = { onUninstallNuvioScraper(scraper, repo.url) }) {
                                                                Text("Uninstall", fontSize = 12.sp)
                                                            }
                                                        } else {
                                                            Button(onClick = { onInstallNuvioScraper(scraper, repo.url) }) {
                                                                Icon(Icons.Rounded.Download, null, modifier = Modifier.size(15.dp))
                                                                Spacer(Modifier.width(4.dp))
                                                                Text("Install", fontSize = 12.sp)
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptySourcesCard(message: String) {
    Surface(
        color = NuvioSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.08f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = NuvioTextSecondary,
            modifier = Modifier.padding(16.dp)
        )
    }
}
