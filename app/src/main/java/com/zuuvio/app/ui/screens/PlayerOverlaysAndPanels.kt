package com.zuuvio.app.ui.screens

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import coil.compose.AsyncImage
import com.zuuvio.app.data.reikai.OsSubtitle
import com.zuuvio.app.data.reikai.StreamRank
import com.zuuvio.app.model.AppSettings
import com.zuuvio.app.model.Episode
import com.zuuvio.app.model.StreamSource
import com.zuuvio.app.model.SubtitleColorPreset
import com.zuuvio.app.model.SubtitleTrack
import com.zuuvio.app.ui.theme.NuvioSecondary
import com.zuuvio.app.ui.theme.NuvioSurface
import com.zuuvio.app.ui.theme.NuvioSurfaceElevated
import com.zuuvio.app.ui.theme.NuvioTextPrimary
import com.zuuvio.app.ui.theme.NuvioTextSecondary
import com.zuuvio.app.ui.viewmodel.PlaybackSession
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

internal val PlayerGlassFallbackFill = Color.White.copy(alpha = 0.14f)
internal val PlayerGlassRimStroke = Color.White.copy(alpha = 0.22f)

internal data class NuvioPlayerTrackOption(
    val title: String,
    val subtitle: String,
    val selected: Boolean,
    val onSelect: () -> Unit
)

internal enum class NuvioGestureFeedbackKind {
    BRIGHTNESS, VOLUME, SEEK, SPEED, ZOOM
}

internal data class NuvioGestureFeedback(
    val kind: NuvioGestureFeedbackKind,
    val level: Float = 0f,
    val primaryText: String = "",
    val secondaryText: String? = null
)

internal data class PlaybackInfoMetadata(
    val engine: String,
    val videoCodec: String,
    val resolution: String,
    val fps: String,
    val decoderMode: String,
    val audioCodec: String,
    val audioChannels: String,
    val audioRate: String,
    val boostPercent: Int,
    val addonName: String,
    val hostLabel: String,
    val transportLabel: String
)

/**
 * Official Nuvio Gesture Overlay:
 * - Thin 6dp animated vertical bars on opposite screen edges (Brightness right, Volume left + white boost above 100%)
 * - Crisp drop-shadow top-center typography for Seek preview, 2.0x Hold-to-Speed, Double-tap, and Pinch Zoom
 */
@Composable
internal fun NuvioPlayerGestureOverlay(
    feedback: NuvioGestureFeedback?
) {
    AnimatedVisibility(
        visible = feedback != null,
        enter = fadeIn(tween(120)),
        exit = fadeOut(tween(180))
    ) {
        val current = feedback ?: return@AnimatedVisibility
        val accent = MaterialTheme.colorScheme.primary
        val accentBrush = Brush.verticalGradient(listOf(accent, accent.copy(alpha = 0.72f)))

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                when (current.kind) {
                    NuvioGestureFeedbackKind.BRIGHTNESS, NuvioGestureFeedbackKind.VOLUME -> {
                        val isBrightness = current.kind == NuvioGestureFeedbackKind.BRIGHTNESS
                        val maxLevel = if (isBrightness) 1f else 2f
                        val rawLevel = current.level.coerceIn(0f, maxLevel)
                        val percent = (rawLevel * 100f).roundToInt()
                        val trackHeight = minOf(maxHeight / 4, 108.dp)
                        val baseFraction = rawLevel.coerceIn(0f, 1f)
                        val boostFraction = (rawLevel - 1f).coerceIn(0f, 1f)
                        val animatedBase by animateFloatAsState(baseFraction, tween(70), label = "gestureBase")
                        val animatedBoost by animateFloatAsState(boostFraction, tween(70), label = "gestureBoost")

                        Column(
                            modifier = Modifier
                                .align(if (isBrightness) Alignment.CenterEnd else Alignment.CenterStart)
                                .padding(horizontal = 24.dp)
                                .width(6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "$percent%",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    shadow = Shadow(Color.Black.copy(alpha = 0.85f), blurRadius = 8f)
                                ),
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.wrapContentWidth(unbounded = true)
                            )
                            Spacer(Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .width(6.dp)
                                    .height(trackHeight)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(Color.White.copy(alpha = 0.28f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .fillMaxWidth()
                                        .fillMaxHeight(animatedBase)
                                        .background(accentBrush)
                                )
                                if (boostFraction > 0f) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .fillMaxWidth()
                                            .fillMaxHeight(animatedBoost)
                                            .background(Color.White)
                                    )
                                }
                            }
                        }
                    }

                    NuvioGestureFeedbackKind.SEEK,
                    NuvioGestureFeedbackKind.SPEED,
                    NuvioGestureFeedbackKind.ZOOM -> {
                        val shadow = Shadow(Color.Black.copy(alpha = 0.88f), blurRadius = 10f)
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .statusBarsPadding()
                                .padding(top = 34.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = current.primaryText,
                                color = Color.White,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.bodyLarge.copy(shadow = shadow)
                            )
                            current.secondaryText?.let { sec ->
                                Text(
                                    text = sec,
                                    color = if (current.kind == NuvioGestureFeedbackKind.SEEK) accent else Color.White.copy(alpha = 0.85f),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    style = MaterialTheme.typography.bodyMedium.copy(shadow = shadow)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Official Nuvio Interactive Timeline Scrubber:
 * 6dp smooth rounded track -> 10dp on press/drag, showing buffered fraction + accent progress bar.
 */
@Composable
internal fun NuvioTimelineTrack(
    displayedPositionMs: Long,
    durationMs: Long,
    bufferedPositionMs: Long,
    enabled: Boolean = true,
    onScrubChange: (Long) -> Unit,
    onScrubFinished: (Long) -> Unit,
    onTouchChange: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val safeDuration = durationMs.coerceAtLeast(0L)
    val rangeEnd = safeDuration.coerceAtLeast(1L).toFloat()
    val bufferedFraction = if (safeDuration > 0L) (bufferedPositionMs.toFloat() / rangeEnd).coerceIn(0f, 1f) else 0f
    val accent = MaterialTheme.colorScheme.primary
    val accentBrush = remember(accent) {
        Brush.horizontalGradient(listOf(accent, accent.copy(alpha = 0.88f)))
    }
    var scrubPosition by remember { mutableStateOf<Long?>(null) }
    var isInteracting by remember { mutableStateOf(false) }
    val latestOnTouch by rememberUpdatedState(onTouchChange)
    val latestOnScrubChange by rememberUpdatedState(onScrubChange)
    val latestOnScrubFinished by rememberUpdatedState(onScrubFinished)
    LaunchedEffect(isInteracting) { latestOnTouch(isInteracting) }
    DisposableEffect(Unit) { onDispose { latestOnTouch(false) } }

    val trackThickness by animateDpAsState(
        targetValue = if (isInteracting) 10.dp else 6.dp,
        animationSpec = tween(durationMillis = if (isInteracting) 140 else 180),
        label = "nuvioTimelineThickness"
    )

    val currentFraction = if (safeDuration > 0L) {
        ((scrubPosition ?: displayedPositionMs).coerceIn(0L, safeDuration).toFloat() / rangeEnd).coerceIn(0f, 1f)
    } else 0f

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(26.dp)
                .then(
                    if (enabled && safeDuration > 0L) {
                        Modifier.pointerInput(safeDuration) {
                            awaitEachGesture {
                                val down = awaitFirstDown()
                                val w = size.width.toFloat().coerceAtLeast(1f)
                                isInteracting = true
                                var lastPos = ((down.position.x / w).coerceIn(0f, 1f) * safeDuration).toLong()
                                scrubPosition = lastPos
                                latestOnScrubChange(lastPos)
                                down.consume()

                                while (true) {
                                    val event = awaitPointerEvent()
                                    val ch = event.changes.firstOrNull { it.id == down.id } ?: break
                                    if (!ch.pressed) {
                                        ch.consume()
                                        break
                                    }
                                    lastPos = ((ch.position.x / w).coerceIn(0f, 1f) * safeDuration).toLong()
                                    scrubPosition = lastPos
                                    latestOnScrubChange(lastPos)
                                    ch.consume()
                                }

                                isInteracting = false
                                scrubPosition = null
                                latestOnScrubFinished(lastPos)
                            }
                        }
                    } else Modifier
                )
                .drawBehind {
                    val h = trackThickness.toPx()
                    val topY = (size.height - h) / 2f
                    val radius = CornerRadius(h / 2f)
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.24f),
                        topLeft = Offset(0f, topY),
                        size = Size(size.width, h),
                        cornerRadius = radius
                    )
                    if (bufferedFraction > 0f) {
                        drawRoundRect(
                            color = Color.White.copy(alpha = 0.45f),
                            topLeft = Offset(0f, topY),
                            size = Size(size.width * bufferedFraction, h),
                            cornerRadius = radius
                        )
                    }
                    if (currentFraction > 0f) {
                        drawRoundRect(
                            brush = accentBrush,
                            topLeft = Offset(0f, topY),
                            size = Size(size.width * currentFraction, h),
                            cornerRadius = radius
                        )
                    }
                }
        )
    }
}

/**
 * Official Nuvio Floating Playback Speed Popup anchored directly above the Speed pill.
 */
@Composable
internal fun NuvioSpeedPopup(
    visible: Boolean,
    currentSpeed: Float,
    onSpeedSelected: (Float) -> Unit,
    onDismiss: () -> Unit
) {
    if (!visible) return
    val speedOptions = remember { listOf(0.25f, 0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f) }
    val gapPx = with(LocalDensity.current) { 8.dp.roundToPx() }
    val provider = remember(gapPx) { NuvioAboveAnchorProvider(gapPx) }
    val accent = MaterialTheme.colorScheme.primary

    Popup(
        popupPositionProvider = provider,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true)
    ) {
        Column(
            modifier = Modifier
                .width(78.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xEB101016))
                .border(0.75.dp, PlayerGlassRimStroke, RoundedCornerShape(14.dp))
                .padding(vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            speedOptions.asReversed().forEach { spd ->
                val selected = abs(currentSpeed - spd) < 0.01f
                Text(
                    text = if (spd % 1f == 0f) "${spd.toInt()}x" else "${spd}x",
                    color = if (selected) accent else Color.White,
                    fontSize = 13.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .padding(horizontal = 6.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selected) Color.White.copy(alpha = 0.14f) else Color.Transparent)
                        .clickable { onSpeedSelected(spd) }
                        .padding(vertical = 6.dp)
                        .width(66.dp)
                )
            }
        }
    }
}

private class NuvioAboveAnchorProvider(private val gapPx: Int) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize
    ): IntOffset {
        val maxX = (windowSize.width - popupContentSize.width).coerceAtLeast(0)
        val x = (anchorBounds.center.x - popupContentSize.width / 2).coerceIn(0, maxX)
        val above = anchorBounds.top - gapPx - popupContentSize.height
        val y = if (above >= 0) above else (anchorBounds.bottom + gapPx)
        return IntOffset(x, y)
    }
}

/**
 * Official Nuvio Clock & End Time Overlay (Top-Left card).
 */
@Composable
internal fun NuvioClockEndTimeCard(
    currentClock: String,
    endsAtClock: String,
    modifier: Modifier = Modifier
) {
    val accent = MaterialTheme.colorScheme.primary
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = modifier
            .shadow(16.dp, shape, clip = false)
            .background(Color.Black.copy(alpha = 0.58f), shape)
            .border(1.dp, accent.copy(alpha = 0.48f), shape)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = currentClock,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 17.sp
        )
        Text(
            text = "Ends at $endsAtClock",
            color = Color.White.copy(alpha = 0.9f),
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

/**
 * Official Nuvio Device Status Pill (Top-Center when Status Overlay enabled):
 * Network, Wall Clock, Battery %, and Ends At.
 */
@Composable
internal fun NuvioDeviceStatusPill(
    currentClock: String,
    endsAtClock: String,
    hasDuration: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var batteryPct by remember { mutableIntStateOf(100) }
    var isCharging by remember { mutableStateOf(false) }
    var netLabel by remember { mutableStateOf("Wi-Fi") }

    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                intent ?: return
                val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
                if (level >= 0) batteryPct = (level * 100) / scale
                val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                    status == BatteryManager.BATTERY_STATUS_FULL
            }
        }
        runCatching {
            val sticky = context.registerReceiver(receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            sticky?.let { receiver.onReceive(context, it) }
        }
        onDispose { runCatching { context.unregisterReceiver(receiver) } }
    }

    LaunchedEffect(Unit) {
        while (true) {
            netLabel = runCatching {
                val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
                val caps = cm.getNetworkCapabilities(cm.activeNetwork)
                when {
                    caps == null -> "Offline"
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "LTE"
                    else -> "Net"
                }
            }.getOrDefault("Net")
            delay(15_000L)
        }
    }

    val netIcon = when (netLabel) {
        "Wi-Fi" -> Icons.Rounded.Wifi
        "LTE" -> Icons.Rounded.SignalCellularAlt
        "Offline" -> Icons.Rounded.WifiOff
        else -> Icons.Rounded.Wifi
    }

    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = Color.Black.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(netIcon, contentDescription = null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(12.dp))
                Text(netLabel, color = Color.White.copy(alpha = 0.9f), fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
            }
            Text(currentClock, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    if (isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(12.dp)
                )
                Text("$batteryPct%", color = Color.White.copy(alpha = 0.9f), fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
            }
            if (hasDuration) {
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.AccessTime, contentDescription = null, tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(11.dp))
                    Text(endsAtClock, color = Color.White.copy(alpha = 0.9f), fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

/**
 * Official Nuvio Locked Player Overlay:
 * Bottom scrim, centered 72dp glass lock circle + "Tap to unlock controls", bottom read-only progress track & runtime.
 */
@Composable
internal fun NuvioLockedOverlay(
    visible: Boolean,
    displayedPositionMs: Long,
    durationMs: Long,
    bufferedPositionMs: Long,
    showRemainingTime: Boolean,
    onUnlock: () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(180)),
        exit = fadeOut(tween(180)),
        modifier = Modifier.fillMaxSize()
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .clip(RoundedCornerShape(24.dp))
                    .clickable(onClick = onUnlock)
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(PlayerGlassFallbackFill)
                        .border(0.75.dp, PlayerGlassRimStroke, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = "Unlock",
                        tint = Color.White,
                        modifier = Modifier.size(32.dp)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Tap to unlock controls",
                    color = Color.White.copy(alpha = 0.95f),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .displayCutoutPadding()
                    .padding(horizontal = 24.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                NuvioTimelineTrack(
                    displayedPositionMs = displayedPositionMs,
                    durationMs = durationMs,
                    bufferedPositionMs = bufferedPositionMs,
                    enabled = false,
                    onScrubChange = {},
                    onScrubFinished = {}
                )
                Text(
                    text = if (showRemainingTime && durationMs > 0L) {
                        "-${formatPlayerClockMs((durationMs - displayedPositionMs).coerceAtLeast(0L))}"
                    } else {
                        "${formatPlayerClockMs(displayedPositionMs)} / ${formatPlayerClockMs(durationMs)}"
                    },
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.align(Alignment.End)
                )
            }
        }
    }
}

/**
 * Official Nuvio Slide-In Frosted Side Panel Container (`width <= 480.dp`, 16dp start corners, "Close" card pill).
 */
@Composable
internal fun NuvioPlayerSidePanel(
    visible: Boolean,
    title: String,
    width: Dp = 480.dp,
    onDismiss: () -> Unit,
    headerActions: (@Composable RowScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(200)),
        exit = fadeOut(tween(160)),
        modifier = Modifier.fillMaxSize()
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.36f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
        ) {
            val resolvedWidth = minOf(maxWidth, width)
            val shape = RoundedCornerShape(topStart = 18.dp, bottomStart = 18.dp)
            Column(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .animateEnterExit(
                        enter = slideInHorizontally(tween(250)) { it },
                        exit = slideOutHorizontally(tween(200)) { it }
                    )
                    .width(resolvedWidth)
                    .fillMaxHeight()
                    .clip(shape)
                    .background(Color(0xEB14141B))
                    .border(0.75.dp, Color.White.copy(alpha = 0.14f), shape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {}
                    .navigationBarsPadding()
                    .displayCutoutPadding()
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        color = Color.White,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        headerActions?.invoke(this)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = 0.10f))
                                .border(0.75.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(12.dp))
                                .clickable(onClick = onDismiss)
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text("Close", color = NuvioTextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                content()
            }
        }
    }
}

@Composable
internal fun NuvioAudioSidePanel(
    visible: Boolean,
    audioOptions: List<NuvioPlayerTrackOption>,
    nightModeEnabled: Boolean,
    volumeBoostEnabled: Boolean,
    onToggleNightMode: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    NuvioPlayerSidePanel(visible = visible, title = "Audio Tracks", width = 440.dp, onDismiss = onDismiss) {
        if (audioOptions.isEmpty()) {
            Text(
                text = "Default audio track active",
                color = NuvioTextSecondary,
                fontSize = 14.sp,
                modifier = Modifier.padding(vertical = 8.dp)
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(audioOptions) { opt ->
                    NuvioPanelOptionRow(
                        title = opt.title,
                        subtitle = opt.subtitle,
                        selected = opt.selected,
                        onClick = opt.onSelect
                    )
                }
            }
        }

        HorizontalDivider(color = Color.White.copy(alpha = 0.10f))

        Surface(
            color = NuvioSurfaceElevated,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.08f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        Icons.Rounded.NightsStay,
                        contentDescription = null,
                        tint = if (nightModeEnabled) MaterialTheme.colorScheme.primary else NuvioTextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("Night Mode Dialogue", color = NuvioTextPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                            if (nightModeEnabled) {
                                Surface(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f), shape = CircleShape) {
                                    Text(
                                        text = "DRC ON",
                                        color = MaterialTheme.colorScheme.primary,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            when {
                                nightModeEnabled -> "Boosting quiet speech & limiting loud peaks"
                                volumeBoostEnabled -> "Balances dialogue & tames explosions • Swipe right for 200%"
                                else -> "Boosts quiet dialogue & limits loud peaks"
                            },
                            color = NuvioTextSecondary,
                            fontSize = 11.sp
                        )
                    }
                }
                Switch(checked = nightModeEnabled, onCheckedChange = onToggleNightMode)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun NuvioSubtitleSidePanel(
    visible: Boolean,
    textOptions: List<NuvioPlayerTrackOption>,
    subDisabled: Boolean,
    onDisableSubtitles: () -> Unit,
    enableOpenSubtitles: Boolean,
    isSearchingOpenSubs: Boolean,
    openSubResults: List<OsSubtitle>,
    onSearchOpenSubs: () -> Unit,
    onSelectOpenSub: (OsSubtitle) -> Unit,
    subtitleSizeSp: Float,
    onSubtitleSizeChange: (Float) -> Unit,
    subtitleColor: SubtitleColorPreset,
    onSubtitleColorChange: (SubtitleColorPreset) -> Unit,
    subtitleDelayMs: Long,
    onSubtitleDelayChange: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    var tab by remember { mutableStateOf("Tracks") }
    NuvioPlayerSidePanel(visible = visible, title = "Subtitles", width = 470.dp, onDismiss = onDismiss) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Tracks", "Online", "Style").forEach { item ->
                val selected = tab == item
                FilterChip(
                    selected = selected,
                    onClick = { tab = item },
                    shape = CircleShape,
                    label = { Text(item, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = Color.Black
                    )
                )
            }
        }

        when (tab) {
            "Tracks" -> {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        NuvioPanelOptionRow(
                            title = "None (Off)",
                            subtitle = "Hide subtitles",
                            selected = subDisabled,
                            onClick = onDisableSubtitles
                        )
                    }
                    if (textOptions.isEmpty()) {
                        item {
                            Text(
                                text = "No embedded subtitles found. Switch to Online tab to search OpenSubtitles.",
                                color = NuvioTextSecondary,
                                fontSize = 12.5.sp,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        }
                    } else {
                        items(textOptions) { opt ->
                            NuvioPanelOptionRow(
                                title = opt.title,
                                subtitle = opt.subtitle,
                                selected = !subDisabled && opt.selected,
                                onClick = opt.onSelect
                            )
                        }
                    }
                }
            }

            "Online" -> {
                if (enableOpenSubtitles) {
                    OutlinedButton(
                        onClick = onSearchOpenSubs,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isSearchingOpenSubs) "Searching OpenSubtitles..." else "Search OpenSubtitles")
                    }
                }
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (openSubResults.isEmpty()) {
                        item {
                            Text(
                                text = if (isSearchingOpenSubs) "Fetching subtitle tracks..." else "Tap Search OpenSubtitles above to load matching subtitles.",
                                color = NuvioTextSecondary,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        }
                    } else {
                        items(openSubResults.take(30), key = { it.fileId }) { sub ->
                            NuvioPanelOptionRow(
                                title = "${sub.language.uppercase()} • ${sub.title}",
                                subtitle = if (sub.hearingImpaired) "HI / SDH" else "OpenSubtitles",
                                selected = false,
                                onClick = { onSelectOpenSub(sub) }
                            )
                        }
                    }
                }
            }

            "Style" -> {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Font Size: ${subtitleSizeSp.toInt()} sp", color = NuvioTextPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                        Slider(
                            value = subtitleSizeSp,
                            onValueChange = onSubtitleSizeChange,
                            valueRange = 12f..32f
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Text Color", color = NuvioTextPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SubtitleColorPreset.entries.forEach { preset ->
                                FilterChip(
                                    selected = subtitleColor == preset,
                                    onClick = { onSubtitleColorChange(preset) },
                                    shape = CircleShape,
                                    label = { Text(preset.label) }
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Sync Offset: ${subtitleDelayMs}ms", color = NuvioTextPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { onSubtitleDelayChange(subtitleDelayMs - 500L) }) { Text("-0.5s") }
                            OutlinedButton(onClick = { onSubtitleDelayChange(0L) }) { Text("Reset") }
                            OutlinedButton(onClick = { onSubtitleDelayChange(subtitleDelayMs + 500L) }) { Text("+0.5s") }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun NuvioSourcesSidePanel(
    visible: Boolean,
    session: PlaybackSession,
    onSwitchStream: (StreamSource) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedAddon by remember(session.availableStreams) { mutableStateOf<String?>(null) }
    val addons = remember(session.availableStreams) {
        session.availableStreams.map { it.addonName.ifBlank { "Source" } }.distinct()
    }
    val filtered = remember(session.availableStreams, selectedAddon) {
        if (selectedAddon == null) session.availableStreams
        else session.availableStreams.filter { it.addonName.ifBlank { "Source" }.equals(selectedAddon, ignoreCase = true) }
    }

    NuvioPlayerSidePanel(visible = visible, title = "Sources (${filtered.size})", width = 520.dp, onDismiss = onDismiss) {
        Text(
            text = session.subtitleLabel.ifBlank { session.title },
            color = NuvioTextSecondary,
            fontSize = 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        if (addons.size > 1) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    NuvioSourceFilterChip(
                        label = "All",
                        selected = selectedAddon == null,
                        onClick = { selectedAddon = null }
                    )
                }
                items(addons, key = { it }) { addon ->
                    NuvioSourceFilterChip(
                        label = addon,
                        selected = selectedAddon.equals(addon, ignoreCase = true),
                        onClick = { selectedAddon = if (selectedAddon.equals(addon, ignoreCase = true)) null else addon }
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            itemsIndexed(filtered, key = { idx, s -> "${s.url}_${s.addonName}_$idx" }) { _, stream ->
                val isCurrent = stream.url == session.streamUrl
                val accent = MaterialTheme.colorScheme.primary
                val addonClean = stream.addonName.ifBlank { "Source" }
                val badges = remember(stream) { StreamRank.badges(stream) }
                val fullBody = remember(stream.title, stream.description) {
                    listOf(stream.title.trim(), stream.description.trim())
                        .filter { it.isNotBlank() }
                        .distinct()
                        .joinToString("\n")
                        .ifBlank { addonClean }
                }

                Surface(
                    color = if (isCurrent) accent.copy(alpha = 0.18f) else NuvioSurfaceElevated,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            if (isCurrent) 1.dp else 0.75.dp,
                            if (isCurrent) accent else Color.White.copy(alpha = 0.10f),
                            RoundedCornerShape(14.dp)
                        )
                        .clickable { onSwitchStream(stream) }
                ) {
                    Column(
                        modifier = Modifier.padding(13.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "$addonClean ${badges.qualityLabel}",
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (badges.isCached) {
                                    Surface(color = Color(0xFF4ADE80).copy(alpha = 0.20f), shape = CircleShape) {
                                        Text(
                                            text = "Instant",
                                            color = Color(0xFF4ADE80),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                } else if (stream.isTorrent) {
                                    Surface(color = Color(0xFFFF9F0A).copy(alpha = 0.20f), shape = CircleShape) {
                                        Text(
                                            text = "P2P",
                                            color = Color(0xFFFF9F0A),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            if (isCurrent) {
                                Surface(color = accent, shape = CircleShape) {
                                    Text(
                                        text = "Playing",
                                        color = Color.Black,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }

                        Text(
                            text = fullBody,
                            color = Color(0xFFD5D7E0),
                            fontSize = 12.sp,
                            lineHeight = 16.5.sp,
                            maxLines = 6,
                            overflow = TextOverflow.Ellipsis
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            val qBg = when (badges.qualityLabel) {
                                "4K", "2K" -> Color(0xFFF5C518)
                                "1080p" -> Color(0xFF4ADE80)
                                "720p" -> Color(0xFF38BDF8)
                                else -> Color(0xFFA0A3B0)
                            }
                            Surface(shape = RoundedCornerShape(5.dp), color = qBg) {
                                Text(
                                    text = badges.qualityLabel,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF0A0A0E),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            badges.primaryCodec?.let { codec ->
                                Text(
                                    text = codec,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = when (codec) {
                                        "H.264" -> Color(0xFF4ADE80)
                                        "HEVC" -> Color(0xFF38BDF8)
                                        else -> Color(0xFFF5C518)
                                    }
                                )
                            }
                            badges.videoTags.filter { it !in setOf("4K", "1080p", "720p", "480p") }.take(2).forEach { tag ->
                                Surface(shape = RoundedCornerShape(5.dp), color = Color.White.copy(alpha = 0.09f)) {
                                    Text(
                                        text = tag,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFF5C518),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            badges.surroundTag?.let { audio ->
                                Text(
                                    text = "$audio SURROUND",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF4ADE80)
                                )
                            } ?: badges.audioTags.take(2).forEach { aTag ->
                                Surface(shape = RoundedCornerShape(5.dp), color = Color.White.copy(alpha = 0.09f)) {
                                    Text(
                                        text = aTag,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            badges.sourceFormat?.let { fmt ->
                                Text(
                                    text = fmt,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF38BDF8)
                                )
                            }
                            badges.sizeLabel?.let { sz ->
                                Text(
                                    text = sz,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White.copy(alpha = 0.92f)
                                )
                            }
                            if (badges.seeds >= 0) {
                                Text(
                                    text = "${badges.seeds} seeds",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (badges.seeds >= 10) Color(0xFF4ADE80) else Color(0xFFFF9F0A)
                                )
                            }
                            badges.langTags.take(3).forEach { lang ->
                                Surface(shape = RoundedCornerShape(5.dp), color = Color.White.copy(alpha = 0.09f)) {
                                    Text(
                                        text = lang,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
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
internal fun NuvioEpisodesSidePanel(
    visible: Boolean,
    session: PlaybackSession,
    panelSeason: Int,
    onSelectSeason: (Int) -> Unit,
    onSelectEpisode: (Episode) -> Unit,
    onDismiss: () -> Unit
) {
    val seasons = remember(session.episodesBySeason) { session.episodesBySeason.keys.sorted() }
    val eps = session.episodesBySeason[panelSeason].orEmpty()

    NuvioPlayerSidePanel(visible = visible, title = "Episodes", width = 480.dp, onDismiss = onDismiss) {
        if (seasons.size > 1) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(seasons, key = { it }) { sNum ->
                    NuvioSourceFilterChip(
                        label = if (sNum == 0) "Specials" else "Season $sNum",
                        selected = sNum == panelSeason,
                        onClick = { onSelectSeason(sNum) }
                    )
                }
            }
        }
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(eps, key = { it.id }) { ep ->
                val isCurrent = ep.season == session.season && ep.number == session.episode
                val accent = MaterialTheme.colorScheme.primary
                Surface(
                    color = if (isCurrent) accent.copy(alpha = 0.20f) else NuvioSurfaceElevated,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            0.75.dp,
                            if (isCurrent) accent else Color.White.copy(alpha = 0.08f),
                            RoundedCornerShape(14.dp)
                        )
                        .clickable { onSelectEpisode(ep) }
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AsyncImage(
                            model = ep.thumbnailUrl ?: session.backdropUrl,
                            contentDescription = ep.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .width(102.dp)
                                .aspectRatio(16f / 9f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(NuvioSurface)
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = if (isCurrent) "Playing • S${ep.season}E${ep.number}" else "S${ep.season}E${ep.number}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isCurrent) accent else NuvioTextSecondary
                            )
                            Text(
                                text = ep.title,
                                color = NuvioTextPrimary,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Official Nuvio Centered Glass PlaybackInfoModal (`520.dp` max width, 24dp radius, structured specs).
 */
@Composable
internal fun NuvioPlaybackInfoDialog(
    visible: Boolean,
    info: PlaybackInfoMetadata,
    onDismiss: () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(200)),
        exit = fadeOut(tween(200)),
        modifier = Modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.65f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                ),
            contentAlignment = Alignment.Center
        ) {
            AnimatedVisibility(
                visible = visible,
                enter = slideInVertically(tween(280)) { it / 3 } + fadeIn(tween(280)),
                exit = slideOutVertically(tween(220)) { it / 3 } + fadeOut(tween(220))
            ) {
                val modalShape = RoundedCornerShape(24.dp)
                Column(
                    modifier = Modifier
                        .widthIn(max = 520.dp)
                        .fillMaxWidth(0.9f)
                        .heightIn(max = 540.dp)
                        .clip(modalShape)
                        .background(Color(0xEB16161B))
                        .border(1.dp, Color.White.copy(alpha = 0.12f), modalShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {}
                        .padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Playback Info", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(36.dp)
                                .background(Color.White.copy(alpha = 0.08f), CircleShape)
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }

                    HorizontalDivider(color = Color.White.copy(alpha = 0.10f))

                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        NuvioInfoSectionHeader("Playback Engine")
                        NuvioInfoSpecRow("Engine", info.engine)
                        NuvioInfoSpecRow("Decoding", info.decoderMode)

                        NuvioInfoSectionHeader("Video Stream")
                        NuvioInfoSpecRow("Codec", info.videoCodec)
                        NuvioInfoSpecRow("Resolution", info.resolution)
                        NuvioInfoSpecRow("Frame Rate", info.fps)

                        NuvioInfoSectionHeader("Audio Stream")
                        NuvioInfoSpecRow("Codec", info.audioCodec)
                        NuvioInfoSpecRow("Channels", info.audioChannels)
                        NuvioInfoSpecRow("Sample Rate", info.audioRate)
                        NuvioInfoSpecRow("Output Gain", "${info.boostPercent}%")

                        NuvioInfoSectionHeader("Source")
                        NuvioInfoSpecRow("Addon", info.addonName)
                        NuvioInfoSpecRow("Host", info.hostLabel)
                        NuvioInfoSpecRow("Transport", info.transportLabel)
                    }
                }
            }
        }
    }
}

@Composable
private fun NuvioInfoSectionHeader(title: String) {
    Text(
        text = title.uppercase(Locale.US),
        color = MaterialTheme.colorScheme.primary,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.8.sp,
        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
    )
}

@Composable
private fun NuvioInfoSpecRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = NuvioTextSecondary, fontSize = 13.sp)
        Text(
            text = value,
            color = NuvioTextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 16.dp)
        )
    }
}

@Composable
private fun NuvioPanelOptionRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val accent = MaterialTheme.colorScheme.primary
    Surface(
        color = if (selected) accent.copy(alpha = 0.22f) else NuvioSurfaceElevated,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                0.75.dp,
                if (selected) accent else Color.White.copy(alpha = 0.08f),
                RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, color = NuvioTextPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (subtitle.isNotBlank()) {
                    Text(subtitle, color = NuvioTextSecondary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            if (selected) {
                Icon(Icons.Rounded.Check, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun NuvioSourceFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val accent = MaterialTheme.colorScheme.primary
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(if (selected) accent else NuvioSurfaceElevated)
            .border(
                1.dp,
                if (selected) accent else Color.White.copy(alpha = 0.14f),
                RoundedCornerShape(20.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            color = if (selected) Color.Black else NuvioTextSecondary,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

internal fun formatPlayerClockMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val hours = totalSec / 3600
    val minutes = (totalSec % 3600) / 60
    val seconds = totalSec % 60
    return if (hours > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
}
