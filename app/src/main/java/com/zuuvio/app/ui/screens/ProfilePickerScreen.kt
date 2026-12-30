package com.zuuvio.app.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.zuuvio.app.data.reikai.PinGuard
import com.zuuvio.app.data.reikai.ProfileLock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zuuvio.app.R
import com.zuuvio.app.model.UserProfile
import com.zuuvio.app.ui.components.nuvioTopSafePadding
import com.zuuvio.app.ui.theme.NuvioBg
import com.zuuvio.app.ui.theme.NuvioBorder
import com.zuuvio.app.ui.theme.NuvioSurface
import com.zuuvio.app.ui.theme.NuvioTextPrimary
import com.zuuvio.app.ui.theme.NuvioTextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfilePickerScreen(
    profiles: List<UserProfile>,
    activeProfileId: String,
    onSelectProfile: (UserProfile) -> Unit,
    onAddProfile: (name: String, emoji: String, accentHex: Long, isKids: Boolean) -> Unit,
    onDeleteProfile: (String) -> Unit,
    onVerifyProfilePin: (UserProfile, String) -> Boolean = { _, _ -> true },
    onUpdateProfilePin: (profileId: String, newPin: String) -> Unit = { _, _ -> }
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var unlockPromptProfile by remember { mutableStateOf<UserProfile?>(null) }
    var managePinProfile by remember { mutableStateOf<UserProfile?>(null) }
    var deleteConfirmProfile by remember { mutableStateOf<UserProfile?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NuvioBg)
            .nuvioTopSafePadding()
            .navigationBarsPadding()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Image(
            painter = painterResource(R.drawable.ic_zuuvio_logo),
            contentDescription = "Zuuvio Logo",
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(16.dp))
        )
        Spacer(Modifier.height(14.dp))
        Text(
            text = "Who's Watching?",
            style = MaterialTheme.typography.headlineLarge,
            color = NuvioTextPrimary
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Each profile keeps its own watchlist & watch progress",
            style = MaterialTheme.typography.bodyMedium,
            color = NuvioTextSecondary
        )
        Spacer(Modifier.height(32.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            maxItemsInEachRow = 3
        ) {
            profiles.forEach { profile ->
                val isSelected = profile.id == activeProfileId
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.clickable {
                        if (profile.isPinLocked && profile.id != activeProfileId) {
                            unlockPromptProfile = profile
                        } else {
                            onSelectProfile(profile)
                        }
                    }
                ) {
                    Box(
                        modifier = Modifier
                            .size(92.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color(profile.accentColorHex).copy(alpha = 0.22f))
                            .border(
                                width = if (isSelected) 2.5.dp else 1.dp,
                                color = if (isSelected) Color(profile.accentColorHex) else NuvioBorder,
                                shape = RoundedCornerShape(22.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = profile.avatarEmoji, fontSize = 36.sp)
                        IconButton(
                            onClick = { managePinProfile = profile },
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .size(28.dp)
                        ) {
                            Icon(
                                imageVector = if (profile.isPinLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                contentDescription = "Profile PIN",
                                tint = if (profile.isPinLocked) MaterialTheme.colorScheme.primary else NuvioTextSecondary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        if (profiles.size > 1) {
                            IconButton(
                                onClick = { deleteConfirmProfile = profile },
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(28.dp)
                            ) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = "Delete profile",
                                    tint = NuvioTextSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = if (profile.isKids) "${profile.name} (Kids)" else profile.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = NuvioTextPrimary
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.clickable { showCreateDialog = true }
            ) {
                Box(
                    modifier = Modifier
                        .size(92.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(NuvioSurface)
                        .border(1.dp, NuvioBorder, RoundedCornerShape(22.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Add,
                        contentDescription = "Add profile",
                        tint = NuvioTextPrimary,
                        modifier = Modifier.size(34.dp)
                    )
                }
                Text(
                    text = "Add Profile",
                    style = MaterialTheme.typography.titleMedium,
                    color = NuvioTextSecondary
                )
            }
        }
    }

    if (unlockPromptProfile != null) {
        val target = unlockPromptProfile!!
        var enteredPin by remember { mutableStateOf("") }
        var pinError by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { unlockPromptProfile = null },
            title = { Text("Enter ${target.name}'s PIN") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = enteredPin,
                        onValueChange = {
                            if (it.length <= ProfileLock.PIN_LENGTH && it.all(Char::isDigit)) {
                                enteredPin = it
                                pinError = null
                            }
                        },
                        label = { Text("4-digit PIN") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (!pinError.isNullOrBlank()) {
                        Text(pinError!!, style = MaterialTheme.typography.labelMedium, color = Color(0xFFFF5252))
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val rem = PinGuard.remainingMs()
                        if (rem > 0L) {
                            pinError = "Too many misses. Wait ${(rem / 1000) + 1}s."
                        } else if (onVerifyProfilePin(target, enteredPin)) {
                            unlockPromptProfile = null
                            onSelectProfile(target)
                        } else {
                            val nextRem = PinGuard.remainingMs()
                            pinError = if (nextRem > 0L) "Locked for ${(nextRem / 1000) + 1}s" else "Incorrect PIN"
                            enteredPin = ""
                        }
                    },
                    enabled = enteredPin.length == ProfileLock.PIN_LENGTH
                ) {
                    Text("Unlock")
                }
            },
            dismissButton = {
                TextButton(onClick = { unlockPromptProfile = null }) { Text("Cancel") }
            }
        )
    }

    if (managePinProfile != null) {
        val target = managePinProfile!!
        var newPin by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { managePinProfile = null },
            title = { Text(if (target.isPinLocked) "Manage ${target.name} PIN" else "Set ${target.name} PIN") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Leave blank or tap Remove PIN to unlock this profile.",
                        style = MaterialTheme.typography.labelMedium,
                        color = NuvioTextSecondary
                    )
                    OutlinedTextField(
                        value = newPin,
                        onValueChange = { if (it.length <= ProfileLock.PIN_LENGTH && it.all(Char::isDigit)) newPin = it },
                        label = { Text("New 4-digit PIN") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateProfilePin(target.id, newPin)
                        managePinProfile = null
                    },
                    enabled = newPin.length == ProfileLock.PIN_LENGTH
                ) {
                    Text("Save PIN")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (target.isPinLocked) {
                        TextButton(
                            onClick = {
                                onUpdateProfilePin(target.id, "")
                                managePinProfile = null
                            }
                        ) {
                            Text("Remove PIN")
                        }
                    }
                    TextButton(onClick = { managePinProfile = null }) { Text("Cancel") }
                }
            }
        )
    }

    if (showCreateDialog) {
        var name by remember { mutableStateOf("") }
        var selectedEmoji by remember { mutableStateOf("🍿") }
        var selectedColor by remember { mutableLongStateOf(0xFF7C4DFF) }
        var isKids by remember { mutableStateOf(false) }

        val emojis = listOf("🎬", "🍿", "🦊", "🚀", "🧸", "🎮", "🐉")
        val colors = listOf(0xFF7C4DFF, 0xFF00BFA5, 0xFFFF5252, 0xFFFFAB00, 0xFF2979FF)

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("New Household Profile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Profile Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("Avatar", style = MaterialTheme.typography.labelMedium, color = NuvioTextSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        emojis.forEach { emoji ->
                            Surface(
                                shape = CircleShape,
                                color = if (emoji == selectedEmoji) Color(selectedColor).copy(alpha = 0.35f) else NuvioSurface,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clickable { selectedEmoji = emoji }
                            ) {
                                Box(contentAlignment = Alignment.Center) { Text(emoji) }
                            }
                        }
                    }

                    Text("Accent", style = MaterialTheme.typography.labelMedium, color = NuvioTextSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        colors.forEach { hex ->
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .border(
                                        width = if (hex == selectedColor) 2.5.dp else 0.dp,
                                        color = Color.White,
                                        shape = CircleShape
                                    )
                                    .clickable { selectedColor = hex }
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = isKids, onCheckedChange = { isKids = it })
                        Text("Kids profile", fontWeight = FontWeight.Medium)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddProfile(name.trim(), selectedEmoji, selectedColor, isKids)
                        showCreateDialog = false
                    },
                    enabled = name.isNotBlank()
                ) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (deleteConfirmProfile != null) {
        val target = deleteConfirmProfile!!
        AlertDialog(
            onDismissRequest = { deleteConfirmProfile = null },
            title = { Text("Delete ${target.name}?") },
            text = {
                Text(
                    text = "This removes this profile's watchlist, collections, and watch history from this device.",
                    color = NuvioTextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteProfile(target.id)
                        deleteConfirmProfile = null
                    }
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmProfile = null }) { Text("Cancel") }
            }
        )
    }
}
