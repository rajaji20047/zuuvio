package com.zuuvio.app.ui.components

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zuuvio.app.data.reikai.Haptic
import com.zuuvio.app.data.reikai.ZuuvioHaptics
import com.zuuvio.app.model.UserProfile
import com.zuuvio.app.ui.theme.LocalHaze
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import kotlin.math.roundToInt

data class FloatingNavItem(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector = icon,
    val isProfileTab: Boolean = false
)

/**
 * Lag-free floating frosted-glass capsule navigation bar:
 * - Zero layout-mutation on scroll (GPU-only graphicsLayer scale/translate)
 * - Fast Haze RenderEffect (14.dp blur, 0 noise shader overhead) when blurEnabled is true
 * - Balanced tab box & label padding with no text clipping
 */
@Composable
fun FloatingNavigationBar(
    items: List<FloatingNavItem>,
    selectedRoute: String?,
    activeProfile: UserProfile,
    onSelect: (FloatingNavItem) -> Unit,
    modifier: Modifier = Modifier,
    collapsed: Boolean = false,
    blurEnabled: Boolean = true
) {
    val view = LocalView.current
    val cs = MaterialTheme.colorScheme
    val haze = LocalHaze.current
    val accent by animateColorAsState(cs.primary, tween(200), label = "navAccent")
    val graphite = Color(0xFF111114)
    val idle = Color.White.copy(alpha = 0.58f)
    val shape = RoundedCornerShape(34.dp)
    val canBlur = blurEnabled && Build.VERSION.SDK_INT >= 31 && haze != null

    // Pure GPU transform for subtle scroll compacting — avoids relayout / subcomposition stutter
    val collapseFrac by animateFloatAsState(
        targetValue = if (collapsed) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.92f, stiffness = 360f),
        label = "navCollapse"
    )

    val glassStyle = remember {
        HazeStyle(
            backgroundColor = graphite,
            tints = listOf(HazeTint(graphite.copy(alpha = 0.74f))),
            blurRadius = 14.dp,
            noiseFactor = 0f
        )
    }

    val selectedIndex = items.indexOfFirst { it.route == selectedRoute }.coerceAtLeast(0)
    val animatedIndex by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 480f),
        label = "navPillIdx"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .height(66.dp)
                .graphicsLayer {
                    val scale = 1f - 0.05f * collapseFrac
                    scaleX = scale
                    scaleY = scale
                    translationY = 6.dp.toPx() * collapseFrac
                }
                .clip(shape)
                .then(if (canBlur) Modifier.hazeEffect(haze!!, glassStyle) else Modifier)
                .background(graphite.copy(alpha = if (canBlur) 0.42f else 0.94f))
                .border(0.75.dp, Color.White.copy(alpha = 0.13f), shape)
        ) {
            val inset = 6.dp
            val slot = (maxWidth - inset * 2) / items.size.coerceAtLeast(1)

            // Sliding accent capsule behind selected destination
            Box(
                modifier = Modifier
                    .offset { IntOffset(((inset + slot * animatedIndex).toPx()).roundToInt(), 0) }
                    .width(slot)
                    .fillMaxHeight()
                    .padding(vertical = inset, horizontal = 2.dp)
                    .clip(RoundedCornerShape(50))
                    .background(accent.copy(alpha = 0.20f))
            )

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = inset),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEach { item ->
                    val sel = selectedRoute == item.route
                    val interaction = remember { MutableInteractionSource() }
                    val pressed by interaction.collectIsPressedAsState()
                    val pressScale by animateFloatAsState(
                        targetValue = if (pressed) 0.92f else 1f,
                        animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow),
                        label = "tabScale"
                    )
                    val iconTint by animateColorAsState(if (sel) accent else idle, tween(160), label = "tabIconTint")
                    val labelTint by animateColorAsState(if (sel) Color.White else idle, tween(160), label = "tabLabelTint")

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(horizontal = 4.dp)
                            .clip(RoundedCornerShape(50))
                            .semantics {
                                role = Role.Tab
                                this.selected = sel
                            }
                            .clickable(interactionSource = interaction, indication = null) {
                                ZuuvioHaptics.perform(view, if (sel) Haptic.TICK else Haptic.CLICK)
                                onSelect(item)
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .graphicsLayer {
                                    scaleX = pressScale
                                    scaleY = pressScale
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (item.isProfileTab) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .border(
                                            width = if (sel) 2.dp else 1.5.dp,
                                            color = if (sel) accent else accent.copy(alpha = 0.65f),
                                            shape = CircleShape
                                        )
                                        .padding(2.5.dp)
                                        .clip(CircleShape)
                                        .background(Color(activeProfile.accentColorHex).copy(alpha = 0.28f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(text = activeProfile.avatarEmoji, fontSize = 11.sp)
                                }
                            } else {
                                Icon(
                                    imageVector = if (sel) item.selectedIcon else item.icon,
                                    contentDescription = item.label,
                                    tint = iconTint,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        Text(
                            text = item.label,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            color = labelTint,
                            fontSize = 11.sp,
                            lineHeight = 13.sp,
                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

/**
 * Progressive edge scrim so content melts softly beneath top/bottom floating chrome.
 */
@Composable
fun ReikaiProgressiveEdge(
    top: Boolean,
    heightDp: Int = 104,
    modifier: Modifier = Modifier,
    alpha: () -> Float = { 1f }
) {
    val bg = MaterialTheme.colorScheme.background
    val stops = remember(bg, top) {
        if (top) {
            arrayOf(
                0f to bg.copy(alpha = 0.90f),
                0.45f to bg.copy(alpha = 0.56f),
                0.80f to bg.copy(alpha = 0.16f),
                1f to Color.Transparent
            )
        } else {
            arrayOf(
                0f to Color.Transparent,
                0.30f to bg.copy(alpha = 0.16f),
                0.65f to bg.copy(alpha = 0.56f),
                1f to bg.copy(alpha = 0.90f)
            )
        }
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(heightDp.dp)
            .graphicsLayer { this.alpha = alpha() }
            .background(Brush.verticalGradient(colorStops = stops))
    )
}
