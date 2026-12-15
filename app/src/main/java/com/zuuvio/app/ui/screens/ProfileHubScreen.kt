package com.zuuvio.app.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zuuvio.app.R
import com.zuuvio.app.model.MediaItem
import com.zuuvio.app.model.WatchProgress
import com.zuuvio.app.data.reikai.Haptic
import com.zuuvio.app.data.reikai.ZuuvioHaptics
import com.zuuvio.app.model.UserProfile
import com.zuuvio.app.ui.components.ContinueWatchingRow
import com.zuuvio.app.ui.components.MediaPosterRow
import com.zuuvio.app.ui.components.ReikaiGlassCircleIconButton
import com.zuuvio.app.ui.components.ReikaiSectionHeader
import com.zuuvio.app.ui.components.ReikaiTopBar
import com.zuuvio.app.ui.components.rememberNuvioSafeBottomPadding
import com.zuuvio.app.ui.theme.NuvioBorder
import com.zuuvio.app.ui.theme.NuvioSurface
import com.zuuvio.app.ui.theme.NuvioTextPrimary
import com.zuuvio.app.ui.theme.NuvioTextSecondary

/**
 * Reikai-style Profile Hub root:
 * - Animated TopBar ("Profile") with Settings gear button (`ic_settings`) & Sources button
 * - Hero Profile Card with sweep-ring gradient avatar, Active badge, Kids/PIN tags
 * - 3-Stat Glass Bar (Saved · Watching · Sources)
 * - "Switch / Manage" & "Edit" buttons
 * - "Who's watching" horizontal avatar rail + "+ Add"
 * - "My list" watchlist row & "Continue watching" row
 */
@Composable
fun ProfileHubScreen(
    activeProfile: UserProfile,
    allProfiles: List<UserProfile>,
    watchlist: List<MediaItem>,
    continueWatching: List<WatchProgress>,
    watchedIds: Set<String>,
    totalSourcesCount: Int,
    onSwitchProfile: (UserProfile) -> Unit,
    onOpenProfilesManager: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAddons: () -> Unit,
    onOpenCloudStream: () -> Unit = onOpenAddons,
    onOpenPlugins: () -> Unit = onOpenAddons,
    onOpenLibrary: () -> Unit,
    onItemClick: (MediaItem) -> Unit,
    onResumeProgress: (WatchProgress) -> Unit,
    onRemoveProgress: (WatchProgress) -> Unit
) {
    val accent = MaterialTheme.colorScheme.primary
    val profileTint = Color(activeProfile.accentColorHex)
    val view = LocalView.current

    val ringBrush = remember(accent, profileTint) {
        Brush.sweepGradient(
            listOf(accent, profileTint, Color.White.copy(alpha = 0.72f), accent)
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = rememberNuvioSafeBottomPadding(102.dp)),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        item(key = "topbar") {
            ReikaiTopBar(
                title = "Profile",
                trailingContent = {
                    ReikaiGlassCircleIconButton(
                        onClick = {
                            ZuuvioHaptics.perform(view, Haptic.TICK)
                            onOpenAddons()
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Extension,
                            contentDescription = "Sources Hub",
                            tint = Color.White,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    ReikaiGlassCircleIconButton(
                        onClick = {
                            ZuuvioHaptics.perform(view, Haptic.CLICK)
                            onOpenSettings()
                        }
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_settings),
                            contentDescription = "Settings",
                            colorFilter = ColorFilter.tint(Color.White),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            )
        }

        // Reikai Profile Identity Hero Card
        item(key = "identity_card") {
            Box(
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                profileTint.copy(alpha = 0.24f),
                                accent.copy(alpha = 0.12f),
                                NuvioSurface
                            )
                        )
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(26.dp))
                    .padding(18.dp)
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Sweep-ring Avatar (static gradient, zero 60fps idle redraw)
                        Box(
                            modifier = Modifier
                                .size(74.dp)
                                .border(3.dp, ringBrush, CircleShape)
                                .padding(5.dp)
                                .clip(CircleShape)
                                .background(NuvioSurface),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(activeProfile.avatarEmoji, fontSize = 30.sp)
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = activeProfile.name,
                                    color = NuvioTextPrimary,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (activeProfile.isPinLocked) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = "PIN Protected",
                                        tint = accent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Text(
                                text = when {
                                    activeProfile.isKids -> "Kids profile • Safe filtering on"
                                    activeProfile.isPinLocked -> "PIN protected profile"
                                    else -> "Active Zuuvio profile"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = NuvioTextSecondary
                            )
                        }
                    }

                    // 3-Column Glass Stat Bar (Reikai style)
                    Surface(
                        color = Color.Black.copy(alpha = 0.42f),
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.08f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ProfileStatCell(
                                value = watchlist.size.toString(),
                                label = "Saved",
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onOpenLibrary() }
                            )
                            Box(
                                modifier = Modifier
                                    .width(0.75.dp)
                                    .height(28.dp)
                                    .background(Color.White.copy(alpha = 0.1f))
                            )
                            ProfileStatCell(
                                value = continueWatching.size.toString(),
                                label = "Watching",
                                modifier = Modifier.weight(1f)
                            )
                            Box(
                                modifier = Modifier
                                    .width(0.75.dp)
                                    .height(28.dp)
                                    .background(Color.White.copy(alpha = 0.1f))
                            )
                            ProfileStatCell(
                                value = totalSourcesCount.toString(),
                                label = "Sources",
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onOpenAddons() }
                            )
                        }
                    }

                    // Action Pills: Edit Profiles & Settings
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ProfilePillButton(
                            icon = Icons.Rounded.SwapHoriz,
                            label = "Profiles & PIN",
                            filled = false,
                            onClick = {
                                ZuuvioHaptics.perform(view, Haptic.TICK)
                                onOpenProfilesManager()
                            },
                            modifier = Modifier.weight(1f)
                        )
                        ProfilePillButton(
                            icon = Icons.Rounded.Edit,
                            label = "Preferences",
                            filled = true,
                            onClick = {
                                ZuuvioHaptics.perform(view, Haptic.CLICK)
                                onOpenSettings()
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Separated Sources Strip: Addons | CloudStream | JS Plugins
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "Addons" to onOpenAddons,
                            "CloudStream" to onOpenCloudStream,
                            "JS Plugins" to onOpenPlugins
                        ).forEach { (label, action) ->
                            Surface(
                                color = Color.White.copy(alpha = 0.06f),
                                shape = CircleShape,
                                border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.12f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(CircleShape)
                                    .clickable {
                                        ZuuvioHaptics.perform(view, Haptic.CLICK)
                                        action()
                                    }
                            ) {
                                Text(
                                    text = label,
                                    color = NuvioTextPrimary,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Who's Watching Avatar Row (Quick Switch)
        if (allProfiles.isNotEmpty()) {
            item(key = "whos_watching") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    ReikaiSectionHeader(
                        title = "Who's watching",
                        subtitle = "Manage",
                        onActionClick = onOpenProfilesManager
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(allProfiles, key = { it.id }) { profile ->
                            val isSelected = profile.id == activeProfile.id
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .width(74.dp)
                                    .clickable {
                                        ZuuvioHaptics.perform(view, Haptic.TICK)
                                        if (!isSelected) {
                                            if (profile.isPinLocked) onOpenProfilesManager() else onSwitchProfile(profile)
                                        }
                                    }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(58.dp)
                                        .clip(CircleShape)
                                        .background(Color(profile.accentColorHex).copy(alpha = 0.22f))
                                        .border(
                                            width = if (isSelected) 2.5.dp else 1.dp,
                                            color = if (isSelected) accent else Color.White.copy(alpha = 0.14f),
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(profile.avatarEmoji, fontSize = 24.sp)
                                }
                                Text(
                                    text = profile.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) NuvioTextPrimary else NuvioTextSecondary,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        item(key = "add_profile_chip") {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .width(74.dp)
                                    .clickable {
                                        ZuuvioHaptics.perform(view, Haptic.TICK)
                                        onOpenProfilesManager()
                                    }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(58.dp)
                                        .clip(CircleShape)
                                        .background(NuvioSurface)
                                        .border(1.dp, NuvioBorder, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Add", tint = NuvioTextPrimary)
                                }
                                Text(
                                    text = "Add",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NuvioTextSecondary
                                )
                            }
                        }
                    }
                }
            }
        }

        if (continueWatching.isNotEmpty()) {
            item(key = "profile_continue") {
                ContinueWatchingRow(
                    items = continueWatching,
                    onResume = onResumeProgress,
                    onRemove = onRemoveProgress
                )
            }
        }

        if (watchlist.isNotEmpty()) {
            item(key = "profile_watchlist") {
                MediaPosterRow(
                    title = "My list",
                    subtitle = "Open library",
                    items = watchlist,
                    watchedIds = watchedIds,
                    onItemClick = onItemClick,
                    onSeeAll = onOpenLibrary
                )
            }
        }
    }
}

@Composable
private fun ProfileStatCell(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = value,
            color = NuvioTextPrimary,
            fontSize = 18.sp,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = NuvioTextSecondary
        )
    }
}

@Composable
private fun ProfilePillButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    filled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.95f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "profileBtnScale"
    )
    Surface(
        color = if (filled) Color.White else Color.White.copy(alpha = 0.08f),
        shape = CircleShape,
        border = if (filled) null else BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
        modifier = modifier
            .height(44.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(CircleShape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (filled) Color.Black else NuvioTextPrimary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                color = if (filled) Color.Black else NuvioTextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
