package com.zuuvio.app.ui.components

import android.os.Build
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.ui.draw.shadow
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
 * Reikai-style floating frosted-glass capsule bottom navigation bar using Haze real-time blur,
 * sliding accent pill, avatar ring on Profile tab, and scroll-collapse animation.
 */
@Composable
fun FloatingNavigationBar(
    items: List<FloatingNavItem>,
    selectedRoute: String?,
    activeProfile: UserProfile,
    onSelect: (FloatingNavItem) -> Unit,
    modifier: Modifier = Modifier,
    collapsed: Boolean = false
) {
    val view = LocalView.current
    val cs = MaterialTheme.colorScheme
    val haze = LocalHaze.current
    val accent by animateColorAsState(cs.primary, tween(250), label = "navAccent")
    val graphite = Color(0xFF111113)
    val idle = Color.White.copy(alpha = 0.52f)
    val shape = RoundedCornerShape(38.dp)
    val canBlur = Build.VERSION.SDK_INT >= 31 && haze != null

    val collapseFrac by animateFloatAsState(
        targetValue = if (collapsed) 1f else 0f,
        animationSpec = spring(dampingRatio = 1f, stiffness = 420f),
        label = "navCollapse"
    )
    val c = collapseFrac.coerceIn(0f, 1f)
    val barHeight = 72.dp - (72.dp - 56.dp) * c
    val widthFraction = 1f - 0.34f * c

    val glassStyle = remember(graphite) {
        HazeStyle(
            backgroundColor = graphite,
            tints = listOf(HazeTint(graphite.copy(alpha = 0.66f))),
            blurRadius = 24.dp,
            noiseFactor = 0.02f
        )
    }

    val selectedIndex = items.indexOfFirst { it.route == selectedRoute }.coerceAtLeast(0)
    val animatedIndex by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = tween(260),
        label = "navPillIdx"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .widthIn(max = 440.dp)
                .fillMaxWidth(widthFraction)
                .height(barHeight)
                .shadow(
                    elevation = 14.dp,
                    shape = shape,
                    ambientColor = Color.Black.copy(alpha = 0.4f),
                    spotColor = Color.Black.copy(alpha = 0.4f)
                )
                .clip(shape)
                .then(if (canBlur) Modifier.hazeEffect(haze!!, glassStyle) else Modifier)
                .background(graphite.copy(alpha = if (canBlur) 0.30f else 0.94f))
                .border(0.6.dp, Color.White.copy(alpha = 0.11f), shape)
        ) {
            val inset = 8.dp - 3.dp * c
            val slot = (maxWidth - inset * 2) / items.size.coerceAtLeast(1)

            // Sliding Reikai accent capsule behind selected destination
            Box(
                modifier = Modifier
                    .offset { IntOffset(((inset + slot * animatedIndex).toPx()).roundToInt(), 0) }
                    .width(slot)
                    .fillMaxHeight()
                    .padding(vertical = inset, horizontal = 2.dp)
                    .clip(RoundedCornerShape(50))
                    .background(accent.copy(alpha = 0.19f))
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
                        targetValue = if (pressed) 0.9f else if (sel) 1.05f else 1f,
                        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
                        label = "tabScale"
                    )
                    val iconTint by animateColorAsState(if (sel) accent else idle, tween(220), label = "tabIconTint")
                    val labelTint by animateColorAsState(if (sel) Color.White.copy(alpha = 0.96f) else idle, tween(220), label = "tabLabelTint")

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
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
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .graphicsLayer {
                                    scaleX = pressScale
                                    scaleY = pressScale
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (item.isProfileTab) {
                                val ringAlpha by animateFloatAsState(if (sel) 1f else 0.65f, tween(220), label = "ringAlpha")
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .border(2.dp, accent.copy(alpha = ringAlpha), CircleShape)
                                        .padding(3.dp)
                                        .clip(CircleShape)
                                        .background(Color(activeProfile.accentColorHex).copy(alpha = 0.25f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(text = activeProfile.avatarEmoji, fontSize = 13.sp)
                                }
                            } else {
                                Crossfade(sel, animationSpec = tween(160), label = "navIconFade") { active ->
                                    Icon(
                                        imageVector = if (active) item.selectedIcon else item.icon,
                                        contentDescription = item.label,
                                        tint = iconTint,
                                        modifier = Modifier.size(23.dp)
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .padding(top = 4.dp * (1f - c))
                                .height(15.dp * (1f - c))
                                .graphicsLayer { alpha = 1f - c },
                            contentAlignment = Alignment.TopCenter
                        ) {
                            Text(
                                text = item.label,
                                maxLines = 1,
                                softWrap = false,
                                color = labelTint,
                                fontSize = 11.sp,
                                fontWeight = if (sel) FontWeight.Bold else FontWeight.SemiBold
                            )
                        }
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
    heightDp: Int = 110,
    modifier: Modifier = Modifier,
    alpha: () -> Float = { 1f }
) {
    val bg = MaterialTheme.colorScheme.background
    val stops = if (top) {
        arrayOf(0f to bg.copy(alpha = 0.92f), 0.4f to bg.copy(alpha = 0.60f), 0.75f to bg.copy(alpha = 0.20f), 1f to Color.Transparent)
    } else {
        arrayOf(0f to Color.Transparent, 0.3f to bg.copy(alpha = 0.18f), 0.65f to bg.copy(alpha = 0.58f), 1f to bg.copy(alpha = 0.92f))
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(heightDp.dp)
            .graphicsLayer { this.alpha = alpha() }
            .background(Brush.verticalGradient(colorStops = stops))
    )
}
