package com.zuuvio.app.ui.screens

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.graphics.Color as AndroidColor
import android.media.AudioManager
import android.media.audiofx.LoudnessEnhancer
import android.net.Uri
import android.util.Rational
import android.util.TypedValue
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Forward30
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Replay30
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.PlayerView
import com.zuuvio.app.cs.TorrentState
import com.zuuvio.app.cs.TorrentStreamer
import com.zuuvio.app.data.reikai.ExternalPlayer
import com.zuuvio.app.data.reikai.Haptic
import com.zuuvio.app.data.reikai.OsSubtitle
import com.zuuvio.app.data.reikai.PlaybackNet
import com.zuuvio.app.data.reikai.ZuuvioHaptics
import com.zuuvio.app.model.AppSettings
import com.zuuvio.app.model.AspectMode
import com.zuuvio.app.model.Episode
import com.zuuvio.app.model.SkipKind
import com.zuuvio.app.model.StreamSource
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
import kotlin.math.roundToInt
import kotlin.math.roundToLong

private enum class PlayerSheet {
    NONE, AUDIO, SUBTITLES, SPEED, SOURCES, EPISODES, INFO
}

private data class TrackOption(
    val group: Tracks.Group,
    val trackIndex: Int,
    val label: String,
    val selected: Boolean
)

@kotlin.OptIn(ExperimentalLayoutApi::class)
@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(
    session: PlaybackSession,
    settings: AppSettings,
    onSaveProgress: (positionMs: Long, durationMs: Long) -> Unit,
    onSwitchStream: (StreamSource) -> Unit,
    onSelectEpisode: (Episode) -> Unit,
    onBack: () -> Unit,
    onMinimize: () -> Unit = {},
    onFailoverStream: (positionMs: Long) -> StreamSource? = { null },
    onStreamHealthy: (addonName: String) -> Unit = {},
    openSubResults: List<OsSubtitle> = emptyList(),
    isSearchingOpenSubs: Boolean = false,
    onSearchOpenSubs: () -> Unit = {},
    onApplyOpenSub: (OsSubtitle, (SubtitleTrack) -> Unit) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val torrentView = LocalView.current
    val torrentActivity = context as? Activity
    val isMagnet = session.isTorrent || session.streamUrl.startsWith("magnet:", ignoreCase = true)
    var resolvedPlayableUrl by remember(session.streamUrl) {
        mutableStateOf(if (isMagnet) null else session.streamUrl)
    }
    var torrentState by remember(session.streamUrl) { mutableStateOf<TorrentState?>(null) }
    var torrentError by remember(session.streamUrl) { mutableStateOf<String?>(null) }

    if (isMagnet) {
        LaunchedEffect(session.streamUrl) {
            torrentError = null
            runCatching {
                TorrentStreamer.start(context, session.streamUrl, session.fileIdx) { st ->
                    torrentState = st
                }
            }.onSuccess { localUrl ->
                resolvedPlayableUrl = localUrl
            }.onFailure { err ->
                torrentError = err.message ?: "Could not start torrent"
            }
        }
    }

    DisposableEffect(session.streamUrl) {
        onDispose {
            if (isMagnet) TorrentStreamer.stop()
        }
    }

    val readyUrl = resolvedPlayableUrl
    if (readyUrl == null) {
        BackHandler {
            if (isMagnet) TorrentStreamer.stop()
            onBack()
        }
        DisposableEffect(torrentError == null) {
            if (torrentError == null) {
                torrentActivity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                torrentView.keepScreenOn = true
            }
            onDispose {
                torrentActivity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                torrentView.keepScreenOn = false
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            LiquidGlassIconButton(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                onClick = {
                    TorrentStreamer.stop()
                    onBack()
                },
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(20.dp)
            )
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(32.dp)
            ) {
                if (torrentError != null) {
                    Text(
                        text = "Torrent Error",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = torrentError!!,
                        style = MaterialTheme.typography.bodyMedium,
                        color = NuvioTextSecondary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(onClick = {
                            if (settings.autoFailoverStream) {
                                val next = onFailoverStream(session.startPositionMs)
                                if (next == null) onBack()
                            } else onBack()
                        }) {
                            Text(if (settings.autoFailoverStream) "Try Backup Stream" else "Go Back")
                        }
                    }
                } else {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    val st = torrentState
                    val statusLine = when {
                        st?.stage == "buffering" && settings.hideTorrentStats -> "Buffering torrent..."
                        st?.stage == "buffering" -> {
                            val pct = (st.progress * 100).roundToInt().coerceIn(0, 100)
                            val kbps = (st.speedBps / 1024L).coerceAtLeast(0L)
                            "Buffering torrent ($pct%) • ${st.peers} peers • ${kbps} KB/s"
                        }
                        else -> "Finding torrent peers..."
                    }
                    Text(
                        text = session.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = statusLine,
                        style = MaterialTheme.typography.bodyMedium,
                        color = NuvioTextSecondary
                    )
                }
            }
        }
        return
    }

    PlayerContent(
        playableUrl = readyUrl,
        session = session,
        settings = settings,
        onSaveProgress = onSaveProgress,
        onSwitchStream = onSwitchStream,
        onSelectEpisode = onSelectEpisode,
        onBack = onBack,
        onMinimize = onMinimize,
        onFailoverStream = onFailoverStream,
        onStreamHealthy = onStreamHealthy,
        openSubResults = openSubResults,
        isSearchingOpenSubs = isSearchingOpenSubs,
        onSearchOpenSubs = onSearchOpenSubs,
        onApplyOpenSub = onApplyOpenSub
    )
}

@kotlin.OptIn(ExperimentalLayoutApi::class)
@OptIn(UnstableApi::class)
@Composable
private fun PlayerContent(
    playableUrl: String,
    session: PlaybackSession,
    settings: AppSettings,
    onSaveProgress: (positionMs: Long, durationMs: Long) -> Unit,
    onSwitchStream: (StreamSource) -> Unit,
    onSelectEpisode: (Episode) -> Unit,
    onBack: () -> Unit,
    onMinimize: () -> Unit,
    onFailoverStream: (positionMs: Long) -> StreamSource?,
    onStreamHealthy: (addonName: String) -> Unit,
    openSubResults: List<OsSubtitle>,
    isSearchingOpenSubs: Boolean,
    onSearchOpenSubs: () -> Unit,
    onApplyOpenSub: (OsSubtitle, (SubtitleTrack) -> Unit) -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val activity = context as? Activity
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }

    var isPlaying by remember { mutableStateOf(true) }
    var isBuffering by remember { mutableStateOf(true) }
    var currentPosMs by remember { mutableLongStateOf(session.startPositionMs) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var showControls by remember { mutableStateOf(true) }
    var isLocked by remember { mutableStateOf(false) }
    var activeSheet by remember { mutableStateOf(PlayerSheet.NONE) }
    var playbackSpeed by remember(settings.defaultPlaybackSpeed) { mutableFloatStateOf(settings.defaultPlaybackSpeed) }
    var resizeModeIndex by remember(settings.defaultAspectMode) {
        mutableIntStateOf(
            when (settings.defaultAspectMode) {
                AspectMode.FIT -> 0
                AspectMode.FILL -> 1
                AspectMode.ZOOM -> 2
            }
        )
    }
    var subtitleSizeSp by remember(settings.subtitleFontSizeSp) { mutableFloatStateOf(settings.subtitleFontSizeSp) }
    var subtitleDelayMs by remember(settings.subtitleDelayMs) { mutableLongStateOf(settings.subtitleDelayMs) }
    var interactionTick by remember { mutableIntStateOf(0) }

    // Gesture HUD state
    var seekFeedbackText by remember { mutableStateOf<String?>(null) }
    var brightnessHud by remember { mutableFloatStateOf(-1f) }
    var volumeHud by remember { mutableFloatStateOf(-1f) }
    var loudnessEnhancer by remember { mutableStateOf<LoudnessEnhancer?>(null) }
    var codecSummary by remember { mutableStateOf("Loading stream info...") }
    var failoverBanner by remember { mutableStateOf<String?>(null) }
    var currentTracks by remember { mutableStateOf(Tracks.EMPTY) }
    var panelSeason by remember(session.season) { mutableIntStateOf(session.season ?: 1) }
    var liveResumePosMs by remember(playableUrl) { mutableLongStateOf(session.startPositionMs) }
    val inPip = activity?.isInPictureInPictureMode == true

    val resizeModes = listOf(
        AspectRatioFrameLayout.RESIZE_MODE_FIT to "Fit",
        AspectRatioFrameLayout.RESIZE_MODE_FILL to "Fill",
        AspectRatioFrameLayout.RESIZE_MODE_ZOOM to "Zoom"
    )
    val seekStepMs = settings.seekIntervalSeconds.coerceIn(5, 60) * 1000L

    // Next episode resolution
    val nextEpisode = remember(session.episodesBySeason, session.season, session.episode) {
        val s = session.season ?: return@remember null
        val e = session.episode ?: return@remember null
        val currentSeasonEps = session.episodesBySeason[s].orEmpty()
        currentSeasonEps.firstOrNull { it.number == e + 1 }
            ?: session.episodesBySeason[s + 1]?.firstOrNull()
    }

    val exoPlayer = remember(playableUrl, settings.hardwareAcceleration, session.subtitles) {
        val okhttpFactory = OkHttpDataSource.Factory(PlaybackNet.client)
            .apply {
                if (session.headers.isNotEmpty()) {
                    setDefaultRequestProperties(session.headers)
                }
            }
        val dataSourceFactory = DefaultDataSource.Factory(context, okhttpFactory)

        val renderersFactory = DefaultRenderersFactory(context).apply {
            setExtensionRendererMode(
                if (settings.hardwareAcceleration) DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON
                else DefaultRenderersFactory.EXTENSION_RENDERER_MODE_OFF
            )
            setEnableDecoderFallback(true)
        }

        val mediaSourceFactory = DefaultMediaSourceFactory(context)
            .setDataSourceFactory(dataSourceFactory)

        val subtitleConfigs = session.subtitles.mapIndexed { index, sub ->
            val mime = if (sub.url.contains(".vtt", ignoreCase = true)) {
                MimeTypes.TEXT_VTT
            } else {
                MimeTypes.APPLICATION_SUBRIP
            }
            MediaItem.SubtitleConfiguration.Builder(Uri.parse(sub.url))
                .setMimeType(mime)
                .setLanguage(sub.lang)
                .setLabel(sub.label)
                .setSelectionFlags(if (index == 0) C.SELECTION_FLAG_DEFAULT else 0)
                .build()
        }

        val mediaItem = MediaItem.Builder()
            .setUri(playableUrl)
            .setSubtitleConfigurations(subtitleConfigs)
            .build()

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                settings.bufferPreset.minBufferMs,
                settings.bufferPreset.maxBufferMs,
                2_500,
                5_000
            )
            .build()

        ExoPlayer.Builder(context, renderersFactory)
            .setMediaSourceFactory(mediaSourceFactory)
            .setLoadControl(loadControl)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                    .build(),
                true
            )
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()
            .apply {
                trackSelectionParameters = trackSelectionParameters.buildUpon().apply {
                    if (settings.preferredAudioLang.isNotBlank()) {
                        setPreferredAudioLanguage(settings.preferredAudioLang)
                    }
                    if (settings.preferredSubtitleLang.equals("off", ignoreCase = true) && session.subtitles.isEmpty()) {
                        setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                    } else if (settings.preferredSubtitleLang.isNotBlank() || session.subtitles.isNotEmpty()) {
                        setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                        if (settings.preferredSubtitleLang.isNotBlank() && !settings.preferredSubtitleLang.equals("off", ignoreCase = true)) {
                            setPreferredTextLanguage(settings.preferredSubtitleLang)
                        }
                    }
                }.build()
                setPlaybackSpeed(playbackSpeed)
                setMediaItem(mediaItem)
                val targetStart = if (liveResumePosMs > 0L) liveResumePosMs else session.startPositionMs
                if (targetStart > 0L) {
                    seekTo(targetStart)
                }
                playWhenReady = true
                prepare()
            }
    }

    BackHandler {
        when {
            activeSheet != PlayerSheet.NONE -> activeSheet = PlayerSheet.NONE
            isLocked -> {
                showControls = true
                interactionTick++
            }
            else -> {
                onSaveProgress(exoPlayer.currentPosition, exoPlayer.duration.coerceAtLeast(0L))
                onBack()
            }
        }
    }

    // Keep screen awake whenever video is playing or buffering; clear when paused cleanly
    LaunchedEffect(isPlaying, isBuffering, activity) {
        val keepOn = isPlaying || isBuffering
        view.keepScreenOn = keepOn
        if (keepOn) {
            activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // Fullscreen system bars, landscape lock & brightness preservation
    DisposableEffect(exoPlayer) {
        val originalOrientation = activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        val originalBrightness = activity?.window?.attributes?.screenBrightness
            ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        view.keepScreenOn = true
        val insetsController = activity?.window?.let { WindowCompat.getInsetsController(it, view) }
        insetsController?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        insetsController?.hide(WindowInsetsCompat.Type.systemBars())

        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onTracksChanged(tracks: Tracks) {
                currentTracks = tracks
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (exoPlayer.duration > 0L) {
                    durationMs = exoPlayer.duration
                }
                val vFmt = exoPlayer.videoFormat
                val aFmt = exoPlayer.audioFormat
                codecSummary = buildString {
                    appendLine("Title: ${session.title}")
                    if (vFmt != null) {
                        appendLine("Video: ${vFmt.width}x${vFmt.height} @ ${if (vFmt.frameRate > 0) "${vFmt.frameRate.toInt()}fps" else "auto"} (${vFmt.sampleMimeType ?: "?"})")
                    } else {
                        appendLine("Video: initializing...")
                    }
                    if (aFmt != null) {
                        appendLine("Audio: ${aFmt.sampleMimeType ?: "?"} • ${aFmt.channelCount}ch • ${aFmt.sampleRate}Hz")
                    }
                    appendLine("Hardware Accel: ${if (settings.hardwareAcceleration) "Enabled" else "Software"}")
                    append("Source: ${Uri.parse(session.streamUrl).host ?: "Local/Stream"}")
                }

                if (playbackState == Player.STATE_ENDED && settings.autoPlayNextEpisode && nextEpisode != null) {
                    onSelectEpisode(nextEpisode)
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                if (settings.autoFailoverStream) {
                    val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
                    val switched = onFailoverStream(pos)
                    failoverBanner = if (switched != null) {
                        "Switched to backup: ${switched.title.ifBlank { switched.addonName }}"
                    } else {
                        "Playback failed (${error.errorCodeName})"
                    }
                } else {
                    failoverBanner = "Playback error (${error.errorCodeName})"
                }
            }
        }
        exoPlayer.addListener(listener)

        onDispose {
            val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
            if (pos > 0L) liveResumePosMs = pos
            onSaveProgress(pos, exoPlayer.duration.coerceAtLeast(0L))
            runCatching { loudnessEnhancer?.release() }
            loudnessEnhancer = null
            exoPlayer.removeListener(listener)
            exoPlayer.release()
            view.keepScreenOn = false
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            activity?.window?.let { win ->
                val lp = win.attributes
                lp.screenBrightness = originalBrightness
                win.attributes = lp
            }
            if (settings.statusBarVisible) {
                insetsController?.show(WindowInsetsCompat.Type.systemBars())
            } else {
                insetsController?.show(WindowInsetsCompat.Type.navigationBars())
            }
            activity?.requestedOrientation = originalOrientation
        }
    }

    // Progress polling
    LaunchedEffect(exoPlayer) {
        while (true) {
            val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
            currentPosMs = pos
            if (pos > 0L) liveResumePosMs = pos
            if (exoPlayer.duration > 0L) {
                durationMs = exoPlayer.duration
                onSaveProgress(currentPosMs, durationMs)
            }
            delay(1000L)
        }
    }

    // Auto-hide controls after configured delay
    LaunchedEffect(showControls, isPlaying, activeSheet, interactionTick, settings.controlsHideDelaySeconds) {
        if (showControls && isPlaying && activeSheet == PlayerSheet.NONE) {
            delay(settings.controlsHideDelaySeconds.coerceIn(2, 15) * 1000L)
            showControls = false
        }
    }

    // Clear gesture HUDs automatically
    LaunchedEffect(seekFeedbackText) {
        if (seekFeedbackText != null) {
            delay(900L)
            seekFeedbackText = null
        }
    }
    LaunchedEffect(brightnessHud) {
        if (brightnessHud >= 0f) {
            delay(1100L)
            brightnessHud = -1f
        }
    }
    LaunchedEffect(volumeHud) {
        if (volumeHud >= 0f) {
            delay(1100L)
            volumeHud = -1f
        }
    }
    LaunchedEffect(failoverBanner) {
        if (failoverBanner != null) {
            delay(3500L)
            failoverBanner = null
        }
    }
    LaunchedEffect(playableUrl, isPlaying) {
        if (isPlaying && session.addonName.isNotBlank()) {
            delay(12_000L)
            onStreamHealthy(session.addonName)
        }
    }

    // Clock + Ends At calculation (matches Nuvio's PlayerClockEndTimeOverlay)
    var currentClock by remember { mutableStateOf("--:--") }
    var endsAtClock by remember { mutableStateOf("--:--") }
    LaunchedEffect(currentPosMs, durationMs, playbackSpeed) {
        val fmt = SimpleDateFormat("HH:mm", Locale.getDefault())
        val now = System.currentTimeMillis()
        currentClock = fmt.format(Date(now))
        if (durationMs > 0L) {
            val remainingMs = ((durationMs - currentPosMs).coerceAtLeast(0L) / playbackSpeed.coerceAtLeast(0.5f)).roundToLong()
            endsAtClock = fmt.format(Date(now + remainingMs))
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(isLocked, settings.seekIntervalSeconds) {
                detectTapGestures(
                    onTap = {
                        interactionTick++
                        showControls = !showControls
                    },
                    onDoubleTap = { offset ->
                        if (isLocked || !settings.enableDoubleTapSeek) return@detectTapGestures
                        interactionTick++
                        val isLeft = offset.x < size.width / 2f
                        if (isLeft) {
                            exoPlayer.seekTo((exoPlayer.currentPosition - seekStepMs).coerceAtLeast(0L))
                            seekFeedbackText = "-${settings.seekIntervalSeconds}s"
                        } else {
                            exoPlayer.seekTo(exoPlayer.currentPosition + seekStepMs)
                            seekFeedbackText = "+${settings.seekIntervalSeconds}s"
                        }
                    }
                )
            }
            .pointerInput(isLocked, settings.enableBrightnessGesture, settings.enableVolumeGesture, settings.volumeBoostEnabled) {
                if (isLocked || (!settings.enableBrightnessGesture && !settings.enableVolumeGesture)) return@pointerInput
                var startX = 0f
                var brightnessValue = activity?.window?.attributes?.screenBrightness?.takeIf { it >= 0f } ?: 0.5f
                var maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                var volFraction = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVol
                val maxBoostFraction = if (settings.volumeBoostEnabled) 2.0f else 1.0f

                detectVerticalDragGestures(
                    onDragStart = { offset ->
                        startX = offset.x
                        brightnessValue = activity?.window?.attributes?.screenBrightness?.takeIf { it >= 0f } ?: 0.5f
                        maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                        val curVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVol
                        if (volFraction <= 1.0f || curVol < 0.98f) volFraction = curVol
                    },
                    onVerticalDrag = { _, dragAmount ->
                        val delta = -dragAmount / (size.height.coerceAtLeast(1) * 0.7f)
                        if (startX < size.width / 2f && settings.enableBrightnessGesture) {
                            brightnessValue = (brightnessValue + delta).coerceIn(0.02f, 1.0f)
                            activity?.window?.let { win ->
                                val lp = win.attributes
                                lp.screenBrightness = brightnessValue
                                win.attributes = lp
                            }
                            brightnessHud = brightnessValue
                        } else if (startX >= size.width / 2f && settings.enableVolumeGesture) {
                            volFraction = (volFraction + delta).coerceIn(0f, maxBoostFraction)
                            val sysVol = (volFraction.coerceAtMost(1f) * maxVol).roundToInt()
                            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, sysVol, 0)
                            val boostGainMb = ((volFraction - 1f).coerceAtLeast(0f) * 1500f).toInt()
                            runCatching {
                                val sid = exoPlayer.audioSessionId
                                if (sid != C.AUDIO_SESSION_ID_UNSET) {
                                    val enh = loudnessEnhancer ?: LoudnessEnhancer(sid).also { loudnessEnhancer = it }
                                    enh.setTargetGain(boostGainMb)
                                    enh.enabled = boostGainMb > 0
                                }
                            }
                            volumeHud = volFraction
                        }
                    }
                )
            }
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = false
                    keepScreenOn = true
                    resizeMode = resizeModes[resizeModeIndex].first
                    layoutParams = FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                }
            },
            update = { playerView ->
                if (playerView.player !== exoPlayer) {
                    playerView.player = exoPlayer
                }
                playerView.keepScreenOn = isPlaying || isBuffering
                playerView.resizeMode = resizeModes[resizeModeIndex].first
                val bgAlpha = (settings.subtitleBgOpacity.coerceIn(0f, 1f) * 255).roundToInt()
                val bgColor = AndroidColor.argb(bgAlpha, 0, 0, 0)
                playerView.subtitleView?.apply {
                    setApplyEmbeddedStyles(false)
                    setFixedTextSize(TypedValue.COMPLEX_UNIT_SP, subtitleSizeSp)
                    setStyle(
                        CaptionStyleCompat(
                            settings.subtitleColorPreset.colorInt,
                            bgColor,
                            AndroidColor.TRANSPARENT,
                            CaptionStyleCompat.EDGE_TYPE_OUTLINE,
                            AndroidColor.BLACK,
                            null
                        )
                    )
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        if (isBuffering) {
            CircularProgressIndicator(
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        // Double-tap Seek HUD
        seekFeedbackText?.let { feedback ->
            Surface(
                color = Color.Black.copy(alpha = 0.72f),
                shape = CircleShape,
                modifier = Modifier
                    .align(Alignment.Center)
                    .border(1.dp, Color.White.copy(alpha = 0.2f), CircleShape)
            ) {
                Text(
                    text = feedback,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 12.dp)
                )
            }
        }

        // Brightness / Volume Swipe HUD
        if (brightnessHud >= 0f) {
            GestureLevelHud(
                icon = Icons.Rounded.BrightnessHigh,
                label = "${(brightnessHud * 100).roundToInt()}%",
                fraction = brightnessHud,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 28.dp)
            )
        }
        if (volumeHud >= 0f) {
            GestureLevelHud(
                icon = Icons.Rounded.VolumeUp,
                label = "${(volumeHud * 100).roundToInt()}%",
                fraction = volumeHud.coerceIn(0f, 1f),
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 28.dp)
            )
        }

        // Failover / Status HUD
        failoverBanner?.let { msg ->
            Surface(
                color = Color.Black.copy(alpha = 0.78f),
                shape = CircleShape,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 74.dp)
                    .border(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f), CircleShape)
            ) {
                Text(
                    text = msg,
                    color = Color.White,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
        }

        // Real SkipTimes Intro / Recap / Outro Overlay (TheIntroDB + IntroDB), with fallback intro heuristic
        val activeSkip = session.skipSegments.firstOrNull { seg ->
            currentPosMs in seg.startMs..(seg.endMs - 1_500L)
        }
        val introEndMs = settings.introEndSeconds.coerceIn(30, 180) * 1000L
        if (!inPip && !isLocked && activeSkip != null) {
            Button(
                onClick = {
                    ZuuvioHaptics.perform(view, Haptic.CLICK)
                    val target = if (durationMs > 0L) minOf(activeSkip.endMs, durationMs) else activeSkip.endMs
                    exoPlayer.seekTo(target)
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color.Black.copy(alpha = 0.78f)),
                shape = CircleShape,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 24.dp, bottom = if (showControls) 128.dp else 28.dp)
                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.75f), CircleShape)
            ) {
                Icon(Icons.Rounded.FastForward, contentDescription = null, tint = Color.White)
                Spacer(Modifier.width(6.dp))
                Text(activeSkip.kind.label, color = Color.White, fontWeight = FontWeight.SemiBold)
            }
        } else if (!inPip && !isLocked && session.skipSegments.isEmpty() && settings.autoSkipIntro && currentPosMs in 5_000L..introEndMs && durationMs > introEndMs + 30_000L) {
            Button(
                onClick = {
                    ZuuvioHaptics.perform(view, Haptic.CLICK)
                    exoPlayer.seekTo(introEndMs)
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color.Black.copy(alpha = 0.75f)),
                shape = CircleShape,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 24.dp, bottom = if (showControls) 128.dp else 28.dp)
                    .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
            ) {
                Icon(Icons.Rounded.FastForward, contentDescription = null, tint = Color.White)
                Spacer(Modifier.width(6.dp))
                Text("Skip Intro", color = Color.White, fontWeight = FontWeight.SemiBold)
            }
        }

        // Next Episode Floating Pill near end of episode
        val remainingMs = (durationMs - currentPosMs).coerceAtLeast(0L)
        val nextPromptMs = settings.nextEpisodePromptSeconds.coerceIn(10, 90) * 1000L
        if (!inPip && !isLocked && activeSkip == null && settings.showNextEpisodeButton && nextEpisode != null && durationMs > 60_000L && remainingMs in 1_000L..nextPromptMs) {
            Button(
                onClick = { onSelectEpisode(nextEpisode) },
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                shape = CircleShape,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 24.dp, bottom = if (showControls) 128.dp else 28.dp)
            ) {
                Icon(Icons.Rounded.SkipNext, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text("Next: S${nextEpisode.season}E${nextEpisode.number}", fontWeight = FontWeight.Bold)
            }
        }

        // Locked Mode Minimal Unlock Pill
        if (!inPip && isLocked && showControls) {
            Surface(
                color = Color.Black.copy(alpha = 0.7f),
                shape = CircleShape,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 20.dp)
                    .border(1.dp, Color.White.copy(alpha = 0.2f), CircleShape)
                    .clickable {
                        isLocked = false
                        interactionTick++
                    }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = "Unlock", tint = Color.White, modifier = Modifier.size(18.dp))
                    Text("Screen Locked • Tap to Unlock", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                }
            }
        }

        // Full Nuvio Player Controls Overlay
        AnimatedVisibility(
            visible = !inPip && showControls && !isLocked,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Black.copy(alpha = 0.72f),
                            0.3f to Color.Black.copy(alpha = 0.25f),
                            0.7f to Color.Black.copy(alpha = 0.25f),
                            1.0f to Color.Black.copy(alpha = 0.85f)
                        )
                    )
            ) {
                // Top Control Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        LiquidGlassIconButton(
                            icon = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            onClick = onBack
                        )
                        Column {
                            Text(
                                text = session.title,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = NuvioTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = session.subtitleLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = NuvioTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Clock & End Time Pill (Nuvio PlayerClockEndTimeOverlay)
                        if (settings.showPlayerStatusOverlay) {
                            val fmt = exoPlayer.videoFormat
                            val statusText = listOfNotNull(
                                fmt?.let { "${it.height}p" },
                                "${playbackSpeed}x",
                                if (isBuffering) "Buffering" else null
                            ).joinToString(" • ")
                            if (statusText.isNotBlank()) {
                                Surface(
                                    color = Color.Black.copy(alpha = 0.58f),
                                    shape = CircleShape,
                                    modifier = Modifier.border(0.75.dp, Color.White.copy(alpha = 0.2f), CircleShape)
                                ) {
                                    Text(
                                        text = statusText,
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }

                        if (settings.showPlayerClockEndTime && durationMs > 0L) {
                            Surface(
                                color = Color.Black.copy(alpha = 0.58f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.border(
                                    0.75.dp,
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                                    RoundedCornerShape(12.dp)
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    horizontalAlignment = Alignment.End
                                ) {
                                    Text(currentClock, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Text("Ends at $endsAtClock", color = Color.White.copy(alpha = 0.85f), fontSize = 10.sp)
                                }
                            }
                        }

                        if (!settings.hidePlayerLockButton) {
                            LiquidGlassIconButton(
                                icon = Icons.Rounded.LockOpen,
                                contentDescription = "Lock Screen",
                                onClick = {
                                    isLocked = true
                                    showControls = true
                                }
                            )
                        }

                        if (settings.useMiniPlayer) {
                            LiquidGlassIconButton(
                                icon = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "Minimize to Mini-Player",
                                onClick = {
                                    ZuuvioHaptics.perform(view, Haptic.TICK)
                                    onSaveProgress(exoPlayer.currentPosition, exoPlayer.duration.coerceAtLeast(0L))
                                    onMinimize()
                                }
                            )
                        }

                        if (!settings.hidePlayerPipButton && settings.enablePip && activity != null) {
                            LiquidGlassIconButton(
                                icon = Icons.Rounded.PictureInPictureAlt,
                                contentDescription = "PiP",
                                onClick = {
                                    val params = PictureInPictureParams.Builder()
                                        .setAspectRatio(Rational(16, 9))
                                        .build()
                                    activity.enterPictureInPictureMode(params)
                                }
                            )
                        }

                        LiquidGlassIconButton(
                            icon = Icons.Rounded.Info,
                            contentDescription = "Stream Info",
                            onClick = { activeSheet = PlayerSheet.INFO }
                        )

                        if (!settings.hidePlayerExternalButton) {
                            LiquidGlassIconButton(
                                icon = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = "External Player",
                                onClick = {
                                    ZuuvioHaptics.perform(view, Haptic.CLICK)
                                    exoPlayer.pause()
                                    ExternalPlayer.open(
                                        context,
                                        playableUrl,
                                        session.title,
                                        session.headers,
                                        session.subtitles,
                                        exoPlayer.currentPosition.coerceAtLeast(0L),
                                        settings.externalPlayerPackage
                                    )
                                }
                            )
                        }
                    }
                }

                // Center Transport Buttons (Liquid Glass)
                val replayIcon = if (settings.seekIntervalSeconds >= 30) Icons.Rounded.Replay30 else Icons.Rounded.Replay10
                val forwardIcon = if (settings.seekIntervalSeconds >= 30) Icons.Rounded.Forward30 else Icons.Rounded.Forward10

                Row(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalArrangement = Arrangement.spacedBy(42.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.14f))
                            .border(0.75.dp, Color.White.copy(alpha = 0.2f), CircleShape)
                            .clickable {
                                interactionTick++
                                exoPlayer.seekTo((exoPlayer.currentPosition - seekStepMs).coerceAtLeast(0L))
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(replayIcon, contentDescription = "Rewind", tint = Color.White, modifier = Modifier.size(30.dp))
                    }

                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .clickable {
                            ZuuvioHaptics.perform(view, Haptic.CLICK)
                            interactionTick++
                            if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = "Play/Pause",
                        tint = Color.Black,
                        modifier = Modifier.size(40.dp)
                    )
                }

                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.14f))
                            .border(0.75.dp, Color.White.copy(alpha = 0.2f), CircleShape)
                            .clickable {
                                interactionTick++
                                exoPlayer.seekTo(exoPlayer.currentPosition + seekStepMs)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(forwardIcon, contentDescription = "Forward", tint = Color.White, modifier = Modifier.size(30.dp))
                    }
                }

                // Bottom Timeline + Nuvio Action Toolbar
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val sliderMax = durationMs.coerceAtLeast(1L).toFloat()
                    Slider(
                        value = currentPosMs.toFloat().coerceIn(0f, sliderMax),
                        onValueChange = {
                            interactionTick++
                            exoPlayer.seekTo(it.toLong())
                        },
                        valueRange = 0f..sliderMax,
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = MaterialTheme.colorScheme.primary,
                            inactiveTrackColor = Color.White.copy(alpha = 0.26f)
                        ),
                        modifier = Modifier.height(28.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(formatTime(currentPosMs), style = MaterialTheme.typography.labelMedium, color = Color.White)
                        Text(
                            text = if (durationMs > 0L) "-${formatTime((durationMs - currentPosMs).coerceAtLeast(0L))} / ${formatTime(durationMs)}" else "00:00",
                            style = MaterialTheme.typography.labelMedium,
                            color = NuvioTextSecondary
                        )
                    }

                    // Bottom Quick Toolbar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PlayerToolbarPill(
                            icon = Icons.Rounded.Audiotrack,
                            label = "Audio",
                            onClick = { activeSheet = PlayerSheet.AUDIO }
                        )
                        PlayerToolbarPill(
                            icon = Icons.Rounded.Subtitles,
                            label = "Subtitles",
                            onClick = { activeSheet = PlayerSheet.SUBTITLES }
                        )
                        if (!settings.hidePlayerSpeedButton) {
                            PlayerToolbarPill(
                                icon = Icons.Rounded.Speed,
                                label = "${playbackSpeed}x",
                                onClick = { activeSheet = PlayerSheet.SPEED }
                            )
                        }
                        if (!settings.hidePlayerResizeButton) {
                            PlayerToolbarPill(
                                icon = Icons.Rounded.AspectRatio,
                                label = resizeModes[resizeModeIndex].second,
                                onClick = {
                                    interactionTick++
                                    resizeModeIndex = (resizeModeIndex + 1) % resizeModes.size
                                }
                            )
                        }
                        if (session.availableStreams.size > 1) {
                            PlayerToolbarPill(
                                icon = Icons.Rounded.SwapHoriz,
                                label = "Sources",
                                onClick = { activeSheet = PlayerSheet.SOURCES }
                            )
                        }
                        if (session.episodesBySeason.isNotEmpty()) {
                            PlayerToolbarPill(
                                icon = Icons.Rounded.VideoLibrary,
                                label = "Episodes",
                                onClick = { activeSheet = PlayerSheet.EPISODES }
                            )
                        }
                        if (settings.showNextEpisodeButton && nextEpisode != null) {
                            PlayerToolbarPill(
                                icon = Icons.Rounded.SkipNext,
                                label = "Next",
                                onClick = { onSelectEpisode(nextEpisode) }
                            )
                        }
                    }
                }
            }
        }

        // Official Nuvio Right-Side Glass Panels (Audio, Subtitles, Speed, Sources, Episodes)
        val isSidePanelOpen = activeSheet != PlayerSheet.NONE && activeSheet != PlayerSheet.INFO
        AnimatedVisibility(
            visible = isSidePanelOpen,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(180)),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.48f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { activeSheet = PlayerSheet.NONE }
            )
        }

        AnimatedVisibility(
            visible = isSidePanelOpen,
            enter = slideInHorizontally(tween(240)) { it } + fadeIn(tween(200)),
            exit = slideOutHorizontally(tween(200)) { it } + fadeOut(tween(180)),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
        ) {
            val panelShape = RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp)
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .widthIn(min = 310.dp, max = 420.dp)
                    .fillMaxWidth(0.46f)
                    .clip(panelShape)
                    .background(Color(0xEB13131A))
                    .border(1.dp, Color.White.copy(alpha = 0.12f), panelShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {}
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                val panelTitle = when (activeSheet) {
                    PlayerSheet.AUDIO -> "Audio Tracks"
                    PlayerSheet.SUBTITLES -> "Subtitles"
                    PlayerSheet.SPEED -> "Playback Speed"
                    PlayerSheet.SOURCES -> "Streams"
                    PlayerSheet.EPISODES -> "Episodes"
                    else -> ""
                }
                PlayerPanelHeader(title = panelTitle, onClose = { activeSheet = PlayerSheet.NONE })

                when (activeSheet) {
                    PlayerSheet.AUDIO -> {
                        val audioTracks = remember(currentTracks) { extractTrackOptions(currentTracks, C.TRACK_TYPE_AUDIO) }
                        if (audioTracks.isEmpty()) {
                            Text("Default audio stream active", color = NuvioTextSecondary)
                        } else {
                            LazyColumn(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(audioTracks) { opt ->
                                    TrackRow(
                                        label = opt.label,
                                        selected = opt.selected,
                                        onClick = {
                                            exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters.buildUpon()
                                                .setOverrideForType(TrackSelectionOverride(opt.group.mediaTrackGroup, opt.trackIndex))
                                                .build()
                                            activeSheet = PlayerSheet.NONE
                                        }
                                    )
                                }
                            }
                        }
                    }

                    PlayerSheet.SUBTITLES -> {
                        val textTracks = remember(currentTracks) { extractTrackOptions(currentTracks, C.TRACK_TYPE_TEXT) }
                        val subDisabled = exoPlayer.trackSelectionParameters.disabledTrackTypes.contains(C.TRACK_TYPE_TEXT)

                        TrackRow(
                            label = "Off (Disable Subtitles)",
                            selected = subDisabled,
                            onClick = {
                                exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters.buildUpon()
                                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                                    .build()
                                activeSheet = PlayerSheet.NONE
                            }
                        )

                        if (settings.enableOpenSubtitles) {
                            OutlinedButton(
                                onClick = onSearchOpenSubs,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (isSearchingOpenSubs) "Searching OpenSubtitles..." else "Search Online Subtitles")
                            }
                        }

                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(textTracks) { opt ->
                                TrackRow(
                                    label = opt.label,
                                    selected = !subDisabled && opt.selected,
                                    onClick = {
                                        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters.buildUpon()
                                            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                                            .setOverrideForType(TrackSelectionOverride(opt.group.mediaTrackGroup, opt.trackIndex))
                                            .build()
                                        activeSheet = PlayerSheet.NONE
                                    }
                                )
                            }
                            if (openSubResults.isNotEmpty()) {
                                item {
                                    Text(
                                        text = "OpenSubtitles Results",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(top = 6.dp)
                                    )
                                }
                                items(openSubResults.take(25), key = { it.fileId }) { sub ->
                                    TrackRow(
                                        label = "${sub.language.uppercase()} • ${sub.title}",
                                        selected = false,
                                        onClick = {
                                            onSaveProgress(exoPlayer.currentPosition, exoPlayer.duration.coerceAtLeast(0L))
                                            onApplyOpenSub(sub) {
                                                activeSheet = PlayerSheet.NONE
                                            }
                                        }
                                    )
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Subtitle Size: ${subtitleSizeSp.toInt()} sp", style = MaterialTheme.typography.labelMedium, color = NuvioTextSecondary)
                            Slider(
                                value = subtitleSizeSp,
                                onValueChange = { subtitleSizeSp = it },
                                valueRange = 12f..30f
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text("Delay: ${subtitleDelayMs}ms", style = MaterialTheme.typography.labelMedium, color = NuvioTextSecondary, modifier = Modifier.weight(1f))
                                OutlinedButton(onClick = { subtitleDelayMs -= 500L }) { Text("-0.5s", fontSize = 11.sp) }
                                OutlinedButton(onClick = { subtitleDelayMs = 0L }) { Text("0", fontSize = 11.sp) }
                                OutlinedButton(onClick = { subtitleDelayMs += 500L }) { Text("+0.5s", fontSize = 11.sp) }
                            }
                        }
                    }

                    PlayerSheet.SPEED -> {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { speed ->
                                val label = if (speed == 1.0f) "1.0x (Normal)" else "${speed}x"
                                TrackRow(
                                    label = label,
                                    selected = playbackSpeed == speed,
                                    onClick = {
                                        playbackSpeed = speed
                                        exoPlayer.setPlaybackSpeed(speed)
                                        activeSheet = PlayerSheet.NONE
                                    }
                                )
                            }
                        }
                    }

                    PlayerSheet.SOURCES -> {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(session.availableStreams) { stream ->
                                val isCurrent = stream.url == session.streamUrl
                                Surface(
                                    color = if (isCurrent) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f) else NuvioSurfaceElevated,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(
                                            0.75.dp,
                                            if (isCurrent) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.08f),
                                            RoundedCornerShape(14.dp)
                                        )
                                        .clickable {
                                            val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
                                            liveResumePosMs = pos
                                            onSaveProgress(pos, exoPlayer.duration.coerceAtLeast(0L))
                                            onSwitchStream(stream)
                                            activeSheet = PlayerSheet.NONE
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                text = stream.quality,
                                                color = NuvioSecondary,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(stream.title.ifBlank { stream.addonName }, color = NuvioTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(stream.addonName, style = MaterialTheme.typography.labelMedium, color = NuvioTextSecondary)
                                        }
                                        if (isCurrent) Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                    }

                    PlayerSheet.EPISODES -> {
                        val seasons = remember(session.episodesBySeason) { session.episodesBySeason.keys.sorted() }
                        if (seasons.size > 1) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(seasons, key = { it }) { sNum ->
                                    FilterChip(
                                        selected = sNum == panelSeason,
                                        onClick = { panelSeason = sNum },
                                        shape = CircleShape,
                                        label = { Text("Season $sNum") }
                                    )
                                }
                            }
                        }
                        val eps = session.episodesBySeason[panelSeason].orEmpty()
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(eps, key = { it.id }) { ep ->
                                val isCurrent = ep.season == session.season && ep.number == session.episode
                                Surface(
                                    color = if (isCurrent) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f) else NuvioSurfaceElevated,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(
                                            0.75.dp,
                                            if (isCurrent) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.08f),
                                            RoundedCornerShape(14.dp)
                                        )
                                        .clickable {
                                            onSelectEpisode(ep)
                                            activeSheet = PlayerSheet.NONE
                                        }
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
                                                .width(96.dp)
                                                .aspectRatio(16f / 9f)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(NuvioSurface)
                                        )
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = if (isCurrent) "Playing • E${ep.number}" else "S${ep.season}E${ep.number}",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (isCurrent) NuvioSecondary else NuvioTextSecondary
                                            )
                                            Text(
                                                text = ep.title,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = NuvioTextPrimary,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    else -> Unit
                }
            }
        }

        // Official Nuvio Centered Glass PlaybackInfoModal
        AnimatedVisibility(
            visible = activeSheet == PlayerSheet.INFO,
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
                        indication = null
                    ) { activeSheet = PlayerSheet.NONE },
                contentAlignment = Alignment.Center
            ) {
                val modalShape = RoundedCornerShape(24.dp)
                Column(
                    modifier = Modifier
                        .widthIn(max = 500.dp)
                        .fillMaxWidth(0.88f)
                        .heightIn(max = 520.dp)
                        .clip(modalShape)
                        .background(Color(0xEB16161B))
                        .border(1.dp, Color.White.copy(alpha = 0.12f), modalShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {}
                        .padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    PlayerPanelHeader(title = "Playback Info", onClose = { activeSheet = PlayerSheet.NONE })

                    Surface(
                        color = NuvioSurfaceElevated,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(0.75.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
                    ) {
                        Text(
                            text = codecSummary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = NuvioTextPrimary,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerPanelHeader(
    title: String,
    onClose: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            color = Color.White,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.08f))
                .border(0.75.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                .clickable(onClick = onClose),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun LiquidGlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.14f))
            .border(0.75.dp, Color.White.copy(alpha = 0.22f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = contentDescription, tint = Color.White, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun PlayerToolbarPill(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Surface(
        color = Color.White.copy(alpha = 0.13f),
        shape = CircleShape,
        modifier = Modifier
            .clip(CircleShape)
            .border(0.75.dp, Color.White.copy(alpha = 0.2f), CircleShape)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(16.dp))
            Text(label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun GestureLevelHud(
    icon: ImageVector,
    label: String,
    fraction: Float,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color.Black.copy(alpha = 0.72f),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier.border(0.75.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(16.dp))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
            LinearProgressIndicator(
                progress = { fraction.coerceIn(0f, 1f) },
                color = MaterialTheme.colorScheme.primary,
                trackColor = Color.White.copy(alpha = 0.25f),
                modifier = Modifier
                    .width(72.dp)
                    .height(5.dp)
                    .clip(CircleShape)
            )
            Text(label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun TrackRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f) else NuvioSurfaceElevated,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, color = NuvioTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            if (selected) {
                Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

private fun extractTrackOptions(tracks: Tracks, trackType: Int): List<TrackOption> {
    val result = mutableListOf<TrackOption>()
    tracks.groups.filter { it.type == trackType }.forEach { group ->
        for (i in 0 until group.length) {
            if (!group.isTrackSupported(i)) continue
            val fmt = group.getTrackFormat(i)
            val lang = fmt.language?.uppercase() ?: "UND"
            val title = fmt.label ?: fmt.codecs ?: "Track ${result.size + 1}"
            result += TrackOption(
                group = group,
                trackIndex = i,
                label = "$lang • $title",
                selected = group.isTrackSelected(i)
            )
        }
    }
    return result
}

private fun formatTime(ms: Long): String {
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
