package com.zuuvio.app.ui.screens

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Context
import android.content.pm.ActivityInfo
import android.graphics.Color as AndroidColor
import android.media.AudioManager
import android.media.audiofx.DynamicsProcessing
import android.media.audiofx.LoudnessEnhancer
import android.net.Uri
import android.os.Build
import android.util.Rational
import android.util.TypedValue
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Forward30
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Replay30
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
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
import com.zuuvio.app.model.StreamSource
import com.zuuvio.app.model.SubtitleTrack
import com.zuuvio.app.ui.components.MediaTitleLogoOrText
import com.zuuvio.app.ui.theme.NuvioTextSecondary
import com.zuuvio.app.ui.viewmodel.PlaybackSession
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.roundToLong

private enum class PlayerSheet {
    NONE, AUDIO, SUBTITLES, SOURCES, EPISODES, INFO
}

private enum class DragGestureMode {
    HORIZONTAL_SEEK, BRIGHTNESS, VOLUME
}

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
    val latestStatusBarVisible by rememberUpdatedState(settings.statusBarVisible)
    var nightModeActive by remember(settings.nightModeAudio) { mutableStateOf(settings.nightModeAudio) }

    // Keep landscape, immersive system bars, and original brightness across stream switches,
    // auto-failovers, episode transitions, and torrent buffering; restore only on player exit.
    DisposableEffect(torrentActivity) {
        val originalOrientation = torrentActivity?.requestedOrientation
            ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        val originalBrightness = torrentActivity?.window?.attributes?.screenBrightness
            ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        torrentActivity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        val insetsController = torrentActivity?.window?.let {
            WindowCompat.getInsetsController(it, torrentView)
        }
        insetsController?.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        insetsController?.hide(WindowInsetsCompat.Type.systemBars())

        onDispose {
            torrentView.keepScreenOn = false
            torrentActivity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            torrentActivity?.window?.let { win ->
                val lp = win.attributes
                lp.screenBrightness = originalBrightness
                win.attributes = lp
            }
            if (latestStatusBarVisible) {
                insetsController?.show(WindowInsetsCompat.Type.systemBars())
            } else {
                insetsController?.show(WindowInsetsCompat.Type.navigationBars())
            }
            torrentActivity?.requestedOrientation = originalOrientation
        }
    }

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
            NuvioGlassCircleButton(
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
        nightModeActive = nightModeActive,
        onToggleNightMode = { nightModeActive = it },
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
    nightModeActive: Boolean,
    onToggleNightMode: (Boolean) -> Unit,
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
    val density = LocalDensity.current
    val activity = context as? Activity
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }

    var isPlaying by remember { mutableStateOf(true) }
    var isBuffering by remember { mutableStateOf(true) }
    var currentPosMs by remember { mutableLongStateOf(session.startPositionMs) }
    var bufferedPosMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var showControls by remember { mutableStateOf(true) }
    var isLocked by remember { mutableStateOf(false) }
    var showLockedOverlay by remember { mutableStateOf(false) }
    var activeSheet by remember { mutableStateOf(PlayerSheet.NONE) }
    var showSpeedPopup by remember { mutableStateOf(false) }
    var showRemainingTime by remember { mutableStateOf(false) }
    var isTimelineTouching by remember { mutableStateOf(false) }

    var playbackSpeed by remember(settings.defaultPlaybackSpeed) { mutableFloatStateOf(settings.defaultPlaybackSpeed) }
    var holdToSpeedActive by remember { mutableStateOf(false) }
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
    var subtitleColor by remember(settings.subtitleColorPreset) { mutableStateOf(settings.subtitleColorPreset) }
    var subtitleDelayMs by remember(settings.subtitleDelayMs) { mutableLongStateOf(settings.subtitleDelayMs) }
    var interactionTick by remember { mutableIntStateOf(0) }

    // Nuvio Unified Gesture Feedback & Live Seek Preview
    var gestureFeedback by remember { mutableStateOf<NuvioGestureFeedback?>(null) }
    var horizontalSeekPreviewMs by remember { mutableStateOf<Long?>(null) }
    var loudnessEnhancer by remember { mutableStateOf<LoudnessEnhancer?>(null) }
    var dynamicsProcessing by remember { mutableStateOf<DynamicsProcessing?>(null) }
    var volumeBoostPct by remember { mutableIntStateOf(100) }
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

    val nextEpisode = remember(session.episodesBySeason, session.season, session.episode) {
        val s = session.season ?: return@remember null
        val e = session.episode ?: return@remember null
        session.episodesBySeason[s].orEmpty().firstOrNull { it.number == e + 1 }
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

    var currentAudioSessionId by remember(exoPlayer) { mutableIntStateOf(exoPlayer.audioSessionId) }

    fun syncAudioEffects(boostPctOverride: Int = volumeBoostPct) {
        val sid = currentAudioSessionId.takeIf { it != C.AUDIO_SESSION_ID_UNSET && it != 0 }
            ?: exoPlayer.audioSessionId.takeIf { it != C.AUDIO_SESSION_ID_UNSET && it != 0 }
            ?: return

        var drcApplied = false
        if (nightModeActive && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching {
                val dp = dynamicsProcessing ?: run {
                    val mbc = DynamicsProcessing.Mbc(true, true, 1).apply {
                        setBand(
                            0,
                            DynamicsProcessing.MbcBand(
                                /* enabled = */ true,
                                /* cutoffFrequency = */ 20_000f,
                                /* attackTime = */ 8f,
                                /* releaseTime = */ 220f,
                                /* ratio = */ 4.5f,
                                /* threshold = */ -22f,
                                /* kneeWidth = */ 6f,
                                /* noiseGateThreshold = */ -70f,
                                /* expanderRatio = */ 1f,
                                /* preGain = */ 4.5f,
                                /* postGain = */ 5.5f
                            )
                        )
                    }
                    val cfg = DynamicsProcessing.Config.Builder(
                        DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
                        2,
                        false, 0,
                        true, 1,
                        false, 0,
                        true
                    ).apply {
                        setMbcAllChannelsTo(mbc)
                        setLimiterAllChannelsTo(
                            DynamicsProcessing.Limiter(
                                /* inUse = */ true,
                                /* enabled = */ true,
                                /* linkGroup = */ 0,
                                /* attackTime = */ 2f,
                                /* releaseTime = */ 80f,
                                /* ratio = */ 10f,
                                /* threshold = */ -4f,
                                /* postGain = */ 0f
                            )
                        )
                    }.build()
                    DynamicsProcessing(0, sid, cfg).also { dynamicsProcessing = it }
                }
                dp.enabled = true
                drcApplied = true
            }
        } else if (!nightModeActive && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching { dynamicsProcessing?.enabled = false }
        }

        val swipeBoostMb = ((boostPctOverride - 100).coerceAtLeast(0) / 100f * 1500f).toInt()
        val nightLiftMb = if (nightModeActive) {
            if (drcApplied) 300 else 750
        } else 0
        val totalGainMb = swipeBoostMb + nightLiftMb
        runCatching {
            if (totalGainMb > 0) {
                val enh = loudnessEnhancer ?: LoudnessEnhancer(sid).also { loudnessEnhancer = it }
                enh.setTargetGain(totalGainMb)
                enh.enabled = true
            } else {
                loudnessEnhancer?.enabled = false
            }
        }
    }

    // Re-sync Night Mode DRC & volume boost whenever toggled, boosted, or audio session ID arrives
    LaunchedEffect(nightModeActive, volumeBoostPct, exoPlayer, currentAudioSessionId) {
        syncAudioEffects(volumeBoostPct)
    }

    BackHandler {
        when {
            showSpeedPopup -> showSpeedPopup = false
            activeSheet != PlayerSheet.NONE -> activeSheet = PlayerSheet.NONE
            isLocked -> {
                showLockedOverlay = true
                interactionTick++
            }
            else -> {
                onSaveProgress(exoPlayer.currentPosition, exoPlayer.duration.coerceAtLeast(0L))
                onBack()
            }
        }
    }

    // Keep screen awake whenever video is playing or buffering
    LaunchedEffect(isPlaying, isBuffering, activity) {
        val keepOn = isPlaying || isBuffering
        view.keepScreenOn = keepOn
        if (keepOn) {
            activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // ExoPlayer listener & release lifecycle (does not reset orientation/bars on stream switch)
    DisposableEffect(exoPlayer) {
        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        view.keepScreenOn = true

        val listener = object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                currentAudioSessionId = audioSessionId
            }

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
            runCatching { dynamicsProcessing?.release() }
            dynamicsProcessing = null
            runCatching { loudnessEnhancer?.release() }
            loudnessEnhancer = null
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    // Progress & buffer polling
    LaunchedEffect(exoPlayer) {
        while (true) {
            val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
            currentPosMs = pos
            bufferedPosMs = exoPlayer.bufferedPosition.coerceAtLeast(0L)
            if (pos > 0L) liveResumePosMs = pos
            if (exoPlayer.duration > 0L) {
                durationMs = exoPlayer.duration
                onSaveProgress(currentPosMs, durationMs)
            }
            delay(1000L)
        }
    }

    // Auto-hide controls & locked overlay
    LaunchedEffect(showControls, isPlaying, activeSheet, showSpeedPopup, isTimelineTouching, interactionTick, settings.controlsHideDelaySeconds) {
        if (showControls && isPlaying && activeSheet == PlayerSheet.NONE && !showSpeedPopup && !isTimelineTouching) {
            delay(settings.controlsHideDelaySeconds.coerceIn(2, 15) * 1000L)
            showControls = false
        }
    }
    LaunchedEffect(showLockedOverlay, isLocked, interactionTick) {
        if (isLocked && showLockedOverlay) {
            delay(3000L)
            showLockedOverlay = false
        }
    }

    // Clear transient gesture feedback automatically (when not holding 2x speed or dragging seek)
    LaunchedEffect(gestureFeedback, holdToSpeedActive, horizontalSeekPreviewMs) {
        val current = gestureFeedback
        if (current != null && !holdToSpeedActive && horizontalSeekPreviewMs == null) {
            delay(1050L)
            if (gestureFeedback == current && !holdToSpeedActive && horizontalSeekPreviewMs == null) {
                gestureFeedback = null
            }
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

    val latestIsLocked = rememberUpdatedState(isLocked)
    val latestHoldActive = rememberUpdatedState(holdToSpeedActive)
    val latestPosMs = rememberUpdatedState(currentPosMs)
    val latestDurationMs = rememberUpdatedState(durationMs)
    val latestPlaybackSpeed = rememberUpdatedState(playbackSpeed)
    val sideEdgeExclusionPx = with(density) { 28.dp.toPx() }
    val horizontalBackEdgePx = with(density) { 24.dp.toPx() }

    val displayedTimelinePos = horizontalSeekPreviewMs ?: currentPosMs

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            // 1. Tap / Double-Tap / Long-Press 2x Hold-to-Speed gestures
            .pointerInput(settings.seekIntervalSeconds, settings.enableDoubleTapSeek) {
                detectTapGestures(
                    onPress = {
                        tryAwaitRelease()
                        if (latestHoldActive.value) {
                            holdToSpeedActive = false
                            exoPlayer.setPlaybackSpeed(latestPlaybackSpeed.value)
                            gestureFeedback = null
                        }
                    },
                    onTap = {
                        if (latestIsLocked.value) {
                            showLockedOverlay = !showLockedOverlay
                            interactionTick++
                        } else if (showSpeedPopup) {
                            showSpeedPopup = false
                        } else {
                            interactionTick++
                            showControls = !showControls
                        }
                    },
                    onDoubleTap = { offset ->
                        if (latestIsLocked.value || !settings.enableDoubleTapSeek) return@detectTapGestures
                        interactionTick++
                        val isLeft = offset.x < size.width / 2f
                        val newPos = if (isLeft) {
                            (exoPlayer.currentPosition - seekStepMs).coerceAtLeast(0L)
                        } else {
                            val d = exoPlayer.duration
                            if (d > 0L) (exoPlayer.currentPosition + seekStepMs).coerceAtMost(d)
                            else exoPlayer.currentPosition + seekStepMs
                        }
                        exoPlayer.seekTo(newPos)
                        currentPosMs = newPos
                        val deltaSec = seekStepMs / 1000L
                        gestureFeedback = NuvioGestureFeedback(
                            kind = NuvioGestureFeedbackKind.SEEK,
                            primaryText = if (isLeft) "-${deltaSec}s" else "+${deltaSec}s"
                        )
                    },
                    onLongPress = {
                        if (latestIsLocked.value) {
                            showLockedOverlay = true
                            interactionTick++
                        } else {
                            holdToSpeedActive = true
                            exoPlayer.setPlaybackSpeed(2.0f)
                            gestureFeedback = NuvioGestureFeedback(
                                kind = NuvioGestureFeedbackKind.SPEED,
                                primaryText = "2.0x",
                                secondaryText = "Speed"
                            )
                        }
                    }
                )
            }
            // 2. Vertical Left=Brightness, Vertical Right=Volume(up to 200%), Horizontal=Swipe-to-Seek
            .pointerInput(
                settings.enableBrightnessGesture,
                settings.enableVolumeGesture,
                settings.volumeBoostEnabled
            ) {
                var maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                var volFraction = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVol
                val maxBoostFraction = if (settings.volumeBoostEnabled) 2.0f else 1.0f

                awaitEachGesture {
                    val down = awaitFirstDown()
                    if (latestIsLocked.value) {
                        while (true) {
                            val ev = awaitPointerEvent()
                            val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                            if (!ch.pressed) break
                            ch.consume()
                        }
                        return@awaitEachGesture
                    }

                    val width = size.width.toFloat().coerceAtLeast(1f)
                    val height = size.height.toFloat().coerceAtLeast(1f)
                    val edgeY = sideEdgeExclusionPx.coerceAtMost(height * 0.25f)
                    val edgeX = horizontalBackEdgePx.coerceAtMost(width * 0.20f)
                    val inTopBottomEdge = down.position.y <= edgeY || down.position.y >= height - edgeY
                    val inBackEdge = down.position.x <= edgeX || down.position.x >= width - edgeX

                    val regionMode = when {
                        inTopBottomEdge -> null
                        down.position.x < width * 0.35f && settings.enableBrightnessGesture -> DragGestureMode.BRIGHTNESS
                        down.position.x > width * 0.65f && settings.enableVolumeGesture -> DragGestureMode.VOLUME
                        else -> null
                    }

                    val initBrightness = activity?.window?.attributes?.screenBrightness?.takeIf { it >= 0f } ?: 0.5f
                    maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                    val curSysVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVol
                    if (volFraction <= 1.0f || curSysVol < 0.98f) volFraction = curSysVol
                    val initVol = volFraction

                    var totalDx = 0f
                    var totalDy = 0f
                    var activationDy = 0f
                    var activeMode: DragGestureMode? = null
                    val seekBaselineMs = latestPosMs.value
                    var previewMs = seekBaselineMs
                    var pinched = false

                    while (true) {
                        val event = awaitPointerEvent()
                        if (event.changes.count { it.pressed } > 1) {
                            pinched = true
                            break
                        }
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break

                        val delta = change.position - change.previousPosition
                        totalDx += delta.x
                        totalDy += delta.y

                        if (activeMode == null) {
                            if (latestHoldActive.value) continue
                            val slop = viewConfiguration.touchSlop
                            val horizDom = !inBackEdge && abs(totalDx) > slop * 2.0f && abs(totalDx) > abs(totalDy) * 1.5f
                            val vertDom = abs(totalDy) > maxOf(slop * 1.8f, height * 0.04f) && abs(totalDy) > abs(totalDx) * 1.3f

                            activeMode = when {
                                horizDom -> DragGestureMode.HORIZONTAL_SEEK
                                vertDom && regionMode == DragGestureMode.BRIGHTNESS -> {
                                    activationDy = totalDy
                                    DragGestureMode.BRIGHTNESS
                                }
                                vertDom && regionMode == DragGestureMode.VOLUME -> {
                                    activationDy = totalDy
                                    DragGestureMode.VOLUME
                                }
                                else -> null
                            }

                            if (activeMode == null) {
                                if (totalDx * totalDx + totalDy * totalDy > slop * slop) {
                                    change.consume()
                                }
                                continue
                            }
                        }

                        when (activeMode) {
                            DragGestureMode.HORIZONTAL_SEEK -> {
                                val dur = latestDurationMs.value
                                val sensSec = when {
                                    dur >= 3_600_000L -> 120f
                                    dur >= 1_800_000L -> 90f
                                    else -> 60f
                                }
                                val offsetMs = ((totalDx / width) * sensSec * 1000f).roundToLong()
                                val target = (seekBaselineMs + offsetMs).let { raw ->
                                    if (dur > 0L) raw.coerceIn(0L, dur) else raw.coerceAtLeast(0L)
                                }
                                previewMs = target
                                horizontalSeekPreviewMs = target
                                val diffSec = ((target - seekBaselineMs) / 1000f).roundToInt()
                                val diffSign = if (diffSec >= 0) "+${diffSec}s" else "${diffSec}s"
                                gestureFeedback = NuvioGestureFeedback(
                                    kind = NuvioGestureFeedbackKind.SEEK,
                                    primaryText = formatPlayerClockMs(target),
                                    secondaryText = diffSign
                                )
                            }

                            DragGestureMode.BRIGHTNESS -> {
                                val activeDy = totalDy - activationDy
                                val frac = (initBrightness + (-activeDy / height) * 1.35f).coerceIn(0.02f, 1.0f)
                                activity?.window?.let { win ->
                                    val lp = win.attributes
                                    lp.screenBrightness = frac
                                    win.attributes = lp
                                }
                                gestureFeedback = NuvioGestureFeedback(
                                    kind = NuvioGestureFeedbackKind.BRIGHTNESS,
                                    level = frac
                                )
                            }

                            DragGestureMode.VOLUME -> {
                                val activeDy = totalDy - activationDy
                                val frac = (initVol + (-activeDy / height) * 1.35f).coerceIn(0f, maxBoostFraction)
                                volFraction = frac
                                val pct = (frac * 100f).roundToInt()
                                volumeBoostPct = pct
                                val sysVol = (frac.coerceAtMost(1f) * maxVol).roundToInt()
                                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, sysVol, 0)
                                syncAudioEffects(pct)
                                gestureFeedback = NuvioGestureFeedback(
                                    kind = NuvioGestureFeedbackKind.VOLUME,
                                    level = frac
                                )
                            }
                        }
                        change.consume()
                    }

                    if (pinched) {
                        horizontalSeekPreviewMs = null
                        gestureFeedback = null
                    } else if (activeMode == DragGestureMode.HORIZONTAL_SEEK && !latestHoldActive.value) {
                        exoPlayer.seekTo(previewMs)
                        currentPosMs = previewMs
                        horizontalSeekPreviewMs = null
                        gestureFeedback = null
                    }
                }
            }
            // 3. Two-finger Pinch to Zoom (Fit / Fill / Zoom)
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    var pinchScale = 1f
                    var committedPinch = false
                    do {
                        val event = awaitPointerEvent()
                        val multi = event.changes.count { it.pressed } > 1
                        if (multi && !latestIsLocked.value) {
                            val z = event.calculateZoom()
                            if (z.isFinite() && z > 0f && z != 1f) {
                                pinchScale *= z
                                if (!committedPinch && pinchScale > 1.16f) {
                                    resizeModeIndex = 2 // Zoom
                                    committedPinch = true
                                    gestureFeedback = NuvioGestureFeedback(NuvioGestureFeedbackKind.ZOOM, primaryText = "Zoom")
                                } else if (!committedPinch && pinchScale < 0.86f) {
                                    resizeModeIndex = 0 // Fit
                                    committedPinch = true
                                    gestureFeedback = NuvioGestureFeedback(NuvioGestureFeedbackKind.ZOOM, primaryText = "Fit")
                                }
                            }
                            event.changes.forEach { it.consume() }
                        }
                    } while (event.changes.any { it.pressed })
                }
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
                            subtitleColor.colorInt,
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

        if (!inPip && isBuffering && (!showControls || isLocked || activeSheet != PlayerSheet.NONE)) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f))
                    .border(0.75.dp, Color.White.copy(alpha = 0.16f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    color = MaterialTheme.colorScheme.primary,
                    strokeWidth = 3.dp,
                    modifier = Modifier.size(30.dp)
                )
            }
        }

        // Official Nuvio Gesture Feedback Overlay (6dp side bars & top-center shadow text)
        if (!inPip) {
            NuvioPlayerGestureOverlay(feedback = gestureFeedback)
        }

        // Failover Banner
        failoverBanner?.let { msg ->
            Surface(
                color = Color.Black.copy(alpha = 0.78f),
                shape = CircleShape,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 66.dp)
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

        // Skip Segments & Next Episode Floating Pill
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
                    .navigationBarsPadding()
                    .displayCutoutPadding()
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
                    .navigationBarsPadding()
                    .displayCutoutPadding()
                    .padding(end = 24.dp, bottom = if (showControls) 128.dp else 28.dp)
                    .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
            ) {
                Icon(Icons.Rounded.FastForward, contentDescription = null, tint = Color.White)
                Spacer(Modifier.width(6.dp))
                Text("Skip Intro", color = Color.White, fontWeight = FontWeight.SemiBold)
            }
        }

        val remainingMs = (durationMs - currentPosMs).coerceAtLeast(0L)
        val nextPromptMs = settings.nextEpisodePromptSeconds.coerceIn(10, 90) * 1000L
        if (!inPip && !isLocked && activeSkip == null && settings.showNextEpisodeButton && nextEpisode != null && durationMs > 60_000L && remainingMs in 1_000L..nextPromptMs) {
            Button(
                onClick = { onSelectEpisode(nextEpisode) },
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                shape = CircleShape,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .displayCutoutPadding()
                    .padding(end = 24.dp, bottom = if (showControls) 128.dp else 28.dp)
            ) {
                Icon(Icons.Rounded.SkipNext, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text("Next: S${nextEpisode.season}E${nextEpisode.number}", fontWeight = FontWeight.Bold)
            }
        }

        // Official Nuvio Locked Overlay
        if (!inPip) {
            NuvioLockedOverlay(
                visible = isLocked && showLockedOverlay,
                displayedPositionMs = currentPosMs,
                durationMs = durationMs,
                bufferedPositionMs = bufferedPosMs,
                showRemainingTime = showRemainingTime,
                onUnlock = {
                    isLocked = false
                    showLockedOverlay = false
                    showControls = true
                    interactionTick++
                }
            )
        }

        // Official Nuvio Main Player Controls Overlay
        AnimatedVisibility(
            visible = !inPip && showControls && !isLocked && activeSheet == PlayerSheet.NONE,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(180)),
            modifier = Modifier.fillMaxSize()
        ) {
            val scrubFadeAlpha by animateFloatAsState(
                targetValue = if (isTimelineTouching) 0f else 1f,
                animationSpec = tween(150),
                label = "nuvioScrubFade"
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Black.copy(alpha = 0.68f),
                            0.28f to Color.Black.copy(alpha = 0.16f),
                            0.68f to Color.Black.copy(alpha = 0.18f),
                            1.0f to Color.Black.copy(alpha = 0.84f)
                        )
                    )
            ) {
                // Top Overlay: Clock Card (left) / Status Pill (center) / Glass Circle Icons (right)
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .displayCutoutPadding()
                        .padding(start = 22.dp, end = 22.dp, top = 16.dp, bottom = 8.dp)
                ) {
                    if (settings.showPlayerClockEndTime && !settings.showPlayerStatusOverlay && durationMs > 0L) {
                        NuvioClockEndTimeCard(
                            currentClock = currentClock,
                            endsAtClock = endsAtClock,
                            modifier = Modifier.align(Alignment.TopStart)
                        )
                    }

                    if (settings.showPlayerStatusOverlay) {
                        NuvioDeviceStatusPill(
                            currentClock = currentClock,
                            endsAtClock = endsAtClock,
                            hasDuration = durationMs > 0L,
                            modifier = Modifier.align(Alignment.TopCenter)
                        )
                    }

                    Row(
                        modifier = Modifier.align(Alignment.TopEnd),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (settings.useMiniPlayer) {
                            NuvioGlassCircleButton(
                                icon = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "Minimize",
                                onClick = {
                                    ZuuvioHaptics.perform(view, Haptic.TICK)
                                    onSaveProgress(exoPlayer.currentPosition, exoPlayer.duration.coerceAtLeast(0L))
                                    onMinimize()
                                }
                            )
                        }
                        if (!settings.hidePlayerPipButton && settings.enablePip && activity != null) {
                            NuvioGlassCircleButton(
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
                        NuvioGlassCircleButton(
                            icon = Icons.Rounded.Info,
                            contentDescription = "Playback Info",
                            onClick = { activeSheet = PlayerSheet.INFO }
                        )
                        if (!settings.hidePlayerExternalButton) {
                            NuvioGlassCircleButton(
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
                        if (!settings.hidePlayerLockButton) {
                            NuvioGlassCircleButton(
                                icon = Icons.Rounded.LockOpen,
                                contentDescription = "Lock Controls",
                                onClick = {
                                    isLocked = true
                                    showLockedOverlay = true
                                    showControls = false
                                    interactionTick++
                                }
                            )
                        }
                        NuvioGlassCircleButton(
                            icon = Icons.Rounded.Close,
                            contentDescription = "Close",
                            onClick = {
                                onSaveProgress(exoPlayer.currentPosition, exoPlayer.duration.coerceAtLeast(0L))
                                onBack()
                            }
                        )
                    }
                }

                // Official Nuvio Center Frosted Glass Transport Cluster (fades cleanly while dragging timeline)
                val replayIcon = if (settings.seekIntervalSeconds >= 30) Icons.Rounded.Replay30 else Icons.Rounded.Replay10
                val forwardIcon = if (settings.seekIntervalSeconds >= 30) Icons.Rounded.Forward30 else Icons.Rounded.Forward10
                Row(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(bottom = 12.dp)
                        .graphicsLayer { alpha = scrubFadeAlpha },
                    horizontalArrangement = Arrangement.spacedBy(42.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NuvioGlassCircleButton(
                        icon = replayIcon,
                        contentDescription = "Rewind",
                        buttonSize = 54.dp,
                        iconSize = 28.dp,
                        onClick = {
                            interactionTick++
                            exoPlayer.seekTo((exoPlayer.currentPosition - seekStepMs).coerceAtLeast(0L))
                        }
                    )

                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.16f))
                            .border(0.75.dp, PlayerGlassRimStroke, CircleShape)
                            .clickable {
                                ZuuvioHaptics.perform(view, Haptic.CLICK)
                                interactionTick++
                                if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (isBuffering) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.primary,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = "Play/Pause",
                            tint = Color.White,
                            modifier = Modifier.size(38.dp)
                        )
                    }

                    NuvioGlassCircleButton(
                        icon = forwardIcon,
                        contentDescription = "Forward",
                        buttonSize = 54.dp,
                        iconSize = 28.dp,
                        onClick = {
                            interactionTick++
                            exoPlayer.seekTo(exoPlayer.currentPosition + seekStepMs)
                        }
                    )
                }

                // Official Nuvio Bottom Stack: Title/Badges/Episode above Timeline -> Inline Seekbar+Runtime -> Frosted Bottom Pill Bar
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .displayCutoutPadding()
                        .padding(start = 22.dp, end = 22.dp, top = 8.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .padding(horizontal = 2.dp)
                            .graphicsLayer { alpha = scrubFadeAlpha },
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        MediaTitleLogoOrText(
                            title = session.title,
                            logoUrl = session.titleLogoUrl,
                            maxLogoHeight = 46.dp,
                            maxLogoWidth = 210.dp
                        ) {
                            Text(
                                text = session.title,
                                color = Color.White,
                                fontSize = 21.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val activeStreamQuality = session.availableStreams
                                .firstOrNull { it.url == session.streamUrl }?.quality
                                ?: exoPlayer.videoFormat?.height?.takeIf { it > 0 }?.let { "${it}p" }
                            activeStreamQuality?.let { q ->
                                Box(
                                    modifier = Modifier
                                        .border(1.dp, Color.White.copy(alpha = 0.45f), CircleShape)
                                        .background(Color.Black.copy(alpha = 0.35f), CircleShape)
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(q, color = Color.White, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            if (session.addonName.isNotBlank()) {
                                Box(
                                    modifier = Modifier
                                        .border(0.75.dp, Color.White.copy(alpha = 0.28f), CircleShape)
                                        .background(Color.White.copy(alpha = 0.10f), CircleShape)
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(session.addonName, color = Color.White.copy(alpha = 0.9f), fontSize = 10.5.sp, fontWeight = FontWeight.Medium)
                                }
                            }
                        }
                        if (session.season != null && session.episode != null) {
                            val epSuffix = session.episodeTitle?.takeIf { it.isNotBlank() }?.let { " • $it" }.orEmpty()
                            Text(
                                text = "S${session.season}E${session.episode}$epSuffix",
                                color = Color.White.copy(alpha = 0.9f),
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = formatPlayerClockMs(displayedTimelinePos),
                            color = Color.White.copy(alpha = 0.95f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.widthIn(min = 42.dp)
                        )
                        NuvioTimelineTrack(
                            displayedPositionMs = displayedTimelinePos,
                            durationMs = durationMs,
                            bufferedPositionMs = bufferedPosMs,
                            onScrubChange = { pos ->
                                interactionTick++
                                horizontalSeekPreviewMs = pos
                            },
                            onScrubFinished = { pos ->
                                interactionTick++
                                horizontalSeekPreviewMs = null
                                exoPlayer.seekTo(pos)
                                currentPosMs = pos
                            },
                            onTouchChange = { touching -> isTimelineTouching = touching },
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = if (durationMs > 0L) {
                                if (showRemainingTime) "-${formatPlayerClockMs((durationMs - displayedTimelinePos).coerceAtLeast(0L))}"
                                else formatPlayerClockMs(durationMs)
                            } else "00:00",
                            color = Color.White.copy(alpha = 0.88f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    interactionTick++
                                    showRemainingTime = !showRemainingTime
                                }
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }

                    // Single Nuvio Frosted Glass Bottom Action Pill Bar
                    Surface(
                        color = Color.White.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .border(0.75.dp, PlayerGlassRimStroke, RoundedCornerShape(24.dp))
                    ) {
                        Row(
                            modifier = Modifier
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            NuvioBottomBarAction(
                                icon = Icons.Rounded.Subtitles,
                                label = "Subtitles",
                                onClick = { activeSheet = PlayerSheet.SUBTITLES }
                            )
                            NuvioBottomBarAction(
                                icon = Icons.Rounded.Audiotrack,
                                label = "Audio",
                                onClick = { activeSheet = PlayerSheet.AUDIO }
                            )
                            if (session.availableStreams.isNotEmpty()) {
                                NuvioBottomBarAction(
                                    icon = Icons.Rounded.SwapHoriz,
                                    label = "Sources",
                                    onClick = { activeSheet = PlayerSheet.SOURCES }
                                )
                            }
                            if (session.episodesBySeason.isNotEmpty()) {
                                NuvioBottomBarAction(
                                    icon = Icons.Rounded.VideoLibrary,
                                    label = "Episodes",
                                    onClick = { activeSheet = PlayerSheet.EPISODES }
                                )
                            }
                            if (settings.showNextEpisodeButton && nextEpisode != null) {
                                NuvioBottomBarAction(
                                    icon = Icons.Rounded.SkipNext,
                                    label = "Next",
                                    onClick = { onSelectEpisode(nextEpisode) }
                                )
                            }
                            if (!settings.hidePlayerSpeedButton) {
                                Box {
                                    NuvioBottomBarAction(
                                        icon = Icons.Rounded.Speed,
                                        label = if (playbackSpeed % 1f == 0f) "${playbackSpeed.toInt()}x" else "${playbackSpeed}x",
                                        onClick = {
                                            interactionTick++
                                            showSpeedPopup = !showSpeedPopup
                                        }
                                    )
                                    NuvioSpeedPopup(
                                        visible = showSpeedPopup,
                                        currentSpeed = playbackSpeed,
                                        onSpeedSelected = { spd ->
                                            playbackSpeed = spd
                                            exoPlayer.setPlaybackSpeed(spd)
                                            showSpeedPopup = false
                                            interactionTick++
                                        },
                                        onDismiss = { showSpeedPopup = false }
                                    )
                                }
                            }
                            if (!settings.hidePlayerResizeButton) {
                                NuvioBottomBarAction(
                                    icon = Icons.Rounded.AspectRatio,
                                    label = resizeModes[resizeModeIndex].second,
                                    onClick = {
                                        interactionTick++
                                        resizeModeIndex = (resizeModeIndex + 1) % resizeModes.size
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Official Nuvio Slide-In Frosted Side Panels & Centered Info Modal
        if (!inPip) {
            val audioTrackOptions = remember(currentTracks) {
                extractTrackOptions(currentTracks, C.TRACK_TYPE_AUDIO).map { opt ->
                    NuvioPlayerTrackOption(
                        title = opt.title,
                        subtitle = opt.subtitle,
                        selected = opt.selected,
                        onSelect = {
                            exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters.buildUpon()
                                .setOverrideForType(TrackSelectionOverride(opt.group.mediaTrackGroup, opt.trackIndex))
                                .build()
                            activeSheet = PlayerSheet.NONE
                        }
                    )
                }
            }
            NuvioAudioSidePanel(
                visible = activeSheet == PlayerSheet.AUDIO,
                audioOptions = audioTrackOptions,
                nightModeEnabled = nightModeActive,
                volumeBoostEnabled = settings.volumeBoostEnabled,
                onToggleNightMode = onToggleNightMode,
                onDismiss = { activeSheet = PlayerSheet.NONE }
            )

            val subDisabled = exoPlayer.trackSelectionParameters.disabledTrackTypes.contains(C.TRACK_TYPE_TEXT)
            val textTrackOptions = remember(currentTracks) {
                extractTrackOptions(currentTracks, C.TRACK_TYPE_TEXT).map { opt ->
                    NuvioPlayerTrackOption(
                        title = opt.title,
                        subtitle = opt.subtitle,
                        selected = opt.selected,
                        onSelect = {
                            exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters.buildUpon()
                                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                                .setOverrideForType(TrackSelectionOverride(opt.group.mediaTrackGroup, opt.trackIndex))
                                .build()
                            activeSheet = PlayerSheet.NONE
                        }
                    )
                }
            }
            NuvioSubtitleSidePanel(
                visible = activeSheet == PlayerSheet.SUBTITLES,
                textOptions = textTrackOptions,
                subDisabled = subDisabled,
                onDisableSubtitles = {
                    exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters.buildUpon()
                        .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                        .build()
                    activeSheet = PlayerSheet.NONE
                },
                enableOpenSubtitles = settings.enableOpenSubtitles,
                isSearchingOpenSubs = isSearchingOpenSubs,
                openSubResults = openSubResults,
                onSearchOpenSubs = onSearchOpenSubs,
                onSelectOpenSub = { sub ->
                    val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
                    liveResumePosMs = pos
                    onSaveProgress(pos, exoPlayer.duration.coerceAtLeast(0L))
                    onApplyOpenSub(sub) {
                        activeSheet = PlayerSheet.NONE
                    }
                },
                subtitleSizeSp = subtitleSizeSp,
                onSubtitleSizeChange = { subtitleSizeSp = it },
                subtitleColor = subtitleColor,
                onSubtitleColorChange = { subtitleColor = it },
                subtitleDelayMs = subtitleDelayMs,
                onSubtitleDelayChange = { subtitleDelayMs = it },
                onDismiss = { activeSheet = PlayerSheet.NONE }
            )

            NuvioSourcesSidePanel(
                visible = activeSheet == PlayerSheet.SOURCES,
                session = session,
                onSwitchStream = { stream ->
                    val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
                    liveResumePosMs = pos
                    onSaveProgress(pos, exoPlayer.duration.coerceAtLeast(0L))
                    onSwitchStream(stream)
                    activeSheet = PlayerSheet.NONE
                },
                onDismiss = { activeSheet = PlayerSheet.NONE }
            )

            NuvioEpisodesSidePanel(
                visible = activeSheet == PlayerSheet.EPISODES,
                session = session,
                panelSeason = panelSeason,
                onSelectSeason = { panelSeason = it },
                onSelectEpisode = { ep ->
                    onSelectEpisode(ep)
                    activeSheet = PlayerSheet.NONE
                },
                onDismiss = { activeSheet = PlayerSheet.NONE }
            )

            val vFmt = exoPlayer.videoFormat
            val aFmt = exoPlayer.audioFormat
            val parsedHost = Uri.parse(session.streamUrl).host ?: "Local / Direct"
            val playbackInfo = remember(vFmt, aFmt, volumeBoostPct, session.addonName, session.streamUrl, settings.hardwareAcceleration) {
                PlaybackInfoMetadata(
                    engine = "Media3 ExoPlayer",
                    videoCodec = vFmt?.sampleMimeType?.substringAfter('/')?.uppercase() ?: "Initializing...",
                    resolution = vFmt?.let { "${it.width}x${it.height}" } ?: "--",
                    fps = vFmt?.frameRate?.takeIf { it > 0f }?.let { String.format(Locale.US, "%.2f fps", it) } ?: "Auto",
                    decoderMode = if (settings.hardwareAcceleration) "Hardware" else "Software",
                    audioCodec = aFmt?.sampleMimeType?.substringAfter('/')?.uppercase() ?: "--",
                    audioChannels = aFmt?.channelCount?.takeIf { it > 0 }?.let { "${it}ch" } ?: "--",
                    audioRate = aFmt?.sampleRate?.takeIf { it > 0 }?.let { "${it} Hz" } ?: "--",
                    boostPercent = volumeBoostPct,
                    addonName = session.addonName.ifBlank { "Direct" },
                    hostLabel = parsedHost,
                    transportLabel = when {
                        session.isTorrent || session.streamUrl.startsWith("magnet:", true) -> "P2P Torrent"
                        session.streamUrl.contains(".m3u8", true) -> "HLS"
                        session.streamUrl.contains(".mpd", true) -> "DASH"
                        else -> "HTTP Direct"
                    }
                )
            }
            NuvioPlaybackInfoDialog(
                visible = activeSheet == PlayerSheet.INFO,
                info = playbackInfo,
                onDismiss = { activeSheet = PlayerSheet.NONE }
            )
        }
    }
}

@Composable
private fun NuvioGlassCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    buttonSize: androidx.compose.ui.unit.Dp = 40.dp,
    iconSize: androidx.compose.ui.unit.Dp = 20.dp
) {
    Box(
        modifier = modifier
            .size(buttonSize)
            .clip(CircleShape)
            .background(PlayerGlassFallbackFill)
            .border(0.75.dp, PlayerGlassRimStroke, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = contentDescription, tint = Color.White, modifier = Modifier.size(iconSize))
    }
}

@Composable
private fun NuvioBottomBarAction(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(18.dp))
        Text(
            text = label,
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            softWrap = false
        )
    }
}

private data class InternalTrackMeta(
    val group: Tracks.Group,
    val trackIndex: Int,
    val title: String,
    val subtitle: String,
    val selected: Boolean
)

private fun extractTrackOptions(tracks: Tracks, trackType: Int): List<InternalTrackMeta> {
    val result = mutableListOf<InternalTrackMeta>()
    tracks.groups.filter { it.type == trackType }.forEach { group ->
        for (i in 0 until group.length) {
            if (!group.isTrackSupported(i)) continue
            val fmt = group.getTrackFormat(i)
            val lang = fmt.language?.uppercase() ?: "UND"
            val name = fmt.label?.takeIf { it.isNotBlank() } ?: "Track ${result.size + 1}"
            val codec = fmt.codecs?.takeIf { it.isNotBlank() } ?: fmt.sampleMimeType?.substringAfter('/')?.uppercase().orEmpty()
            result += InternalTrackMeta(
                group = group,
                trackIndex = i,
                title = "$lang • $name",
                subtitle = codec,
                selected = group.isTrackSelected(i)
            )
        }
    }
    return result
}
