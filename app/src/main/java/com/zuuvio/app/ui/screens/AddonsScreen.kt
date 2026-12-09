package com.zuuvio.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zuuvio.app.model.InstalledAddon
import com.zuuvio.app.ui.components.TagBadge
import com.zuuvio.app.ui.components.nuvioTopSafePadding
import com.zuuvio.app.ui.components.rememberNuvioSafeBottomPadding
import com.zuuvio.app.ui.theme.NuvioBg
import com.zuuvio.app.ui.theme.NuvioSecondary
import com.zuuvio.app.ui.theme.NuvioSurface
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
    onRemoveAddon: (manifestUrl: String) -> Unit
) {
    var manifestUrlInput by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NuvioBg)
            .nuvioTopSafePadding()
            .padding(start = 20.dp, top = 12.dp, end = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = NuvioTextPrimary)
            }
            Text(
                text = "Addons & Extensions",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = NuvioTextPrimary
            )
        }

        Text(
            text = "Connect Stremio-compatible HTTP addon manifests (catalog, meta, stream, subtitles).",
            style = MaterialTheme.typography.bodyMedium,
            color = NuvioTextSecondary
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = manifestUrlInput,
                onValueChange = { manifestUrlInput = it },
                placeholder = { Text("https://.../manifest.json") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = {
                    if (manifestUrlInput.isNotBlank()) {
                        onInstallAddon(manifestUrlInput)
                        manifestUrlInput = ""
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
                                        color = NuvioTextSecondary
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
    }
}
