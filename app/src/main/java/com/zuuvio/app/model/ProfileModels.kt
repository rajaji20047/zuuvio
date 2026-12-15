package com.zuuvio.app.model

import kotlinx.serialization.Serializable

@Serializable
enum class AccentPreset(val label: String, val colorHex: Long) {
    REIKAI("Reikai Red", 0xFFF4161A),
    VIOLET("Zuuvio Violet", 0xFF7C4DFF),
    CRIMSON("Crimson", 0xFFE50914),
    OCEAN("Ocean", 0xFF0A84FF),
    EMERALD("Emerald", 0xFF30D158),
    AMBER("Amber", 0xFFFF9F0A),
    ROSE("Rose", 0xFFFF375F),
    AMETHYST("Amethyst", 0xFFBF5AF2),
    ARCTIC("Arctic Blue", 0xFF64D2FF),
    SUNSET("Sunset", 0xFFFF6B4A),
    GRAPHITE("Monochrome", 0xFFE5E5EA)
}

@Serializable
enum class AppFont(val label: String, val tagline: String) {
    JETBRAINS_SANS("JetBrains Sans", "Default"),
    GOOGLE_SANS_FLEX("Google Sans Flex", "Rounded, friendly"),
    PLUS_JAKARTA("Plus Jakarta Sans", "Warm & geometric"),
    SYSTEM("System", "Device default")
}

@Serializable
enum class CardStyle(val label: String) {
    POSTER("Poster (2:3)"),
    LANDSCAPE("Landscape (16:9)")
}

@Serializable
enum class HeroStyle(val label: String) {
    FULL_BLEED("Full Bleed"),
    CARD("Rounded Card")
}

@Serializable
enum class RowPlacement(val label: String) {
    PIN_TOP("Pinned Top"),
    DEFAULT("Default"),
    PIN_BOTTOM("Pinned Bottom")
}

@Serializable
data class CatalogRowConfig(
    val id: String,
    val originalTitle: String,
    val sourceLabel: String,
    val customDisplayName: String = "",
    val enabled: Boolean = true,
    val heroSourceEnabled: Boolean = true,
    val placement: RowPlacement = RowPlacement.DEFAULT,
    val orderIndex: Int = 0
) {
    val displayTitle: String
        get() = customDisplayName.trim().ifBlank { originalTitle }
}

@Serializable
enum class AspectMode(val label: String) {
    FIT("Fit"),
    FILL("Fill"),
    ZOOM("Zoom")
}

@Serializable
enum class BufferPreset(val label: String, val minBufferMs: Int, val maxBufferMs: Int) {
    LOW_LATENCY("Low Latency", 5_000, 15_000),
    BALANCED("Balanced", 15_000, 50_000),
    HIGH("High Buffer", 30_000, 90_000)
}

@Serializable
enum class SubtitleColorPreset(val label: String, val colorInt: Int) {
    WHITE("White", 0xFFFFFFFF.toInt()),
    YELLOW("Yellow", 0xFFFFEB3B.toInt()),
    CYAN("Cyan", 0xFF00E5FF.toInt())
}

@Serializable
enum class LayoutMode(val label: String) {
    AUTO("Auto"),
    MOBILE("Mobile"),
    TV("Android TV")
}

@Serializable
data class UserProfile(
    val id: String,
    val name: String,
    val avatarEmoji: String = "🎬",
    val accentColorHex: Long = 0xFF7C4DFF,
    val isKids: Boolean = false,
    val pinHash: String = "",
    val pinSalt: String = ""
) {
    val isPinLocked: Boolean get() = pinHash.isNotBlank() && pinSalt.isNotBlank()
}

@Serializable
data class AppSettings(
    // Appearance & Look
    val accentPreset: AccentPreset = AccentPreset.REIKAI,
    val customAccentHex: String = "",
    val enableBlurEffects: Boolean = true,
    val appFont: AppFont = AppFont.JETBRAINS_SANS,
    val amoledBlack: Boolean = true,
    val showNewSoonTags: Boolean = true,

    // Layout (Homescreen & Details)
    val showHeroBanner: Boolean = true,
    val heroStyle: HeroStyle = HeroStyle.FULL_BLEED,
    val showHeroOverview: Boolean = true,
    val cardStyle: CardStyle = CardStyle.POSTER,
    val showRatingBadges: Boolean = true,
    val hideCardLabels: Boolean = false,
    val showCastRow: Boolean = true,

    // Playback -> Player
    val hardwareAcceleration: Boolean = true,
    val defaultPlaybackSpeed: Float = 1.0f,
    val seekIntervalSeconds: Int = 10,
    val controlsHideDelaySeconds: Int = 4,
    val enablePip: Boolean = true,
    val useExternalPlayer: Boolean = false,

    // Playback -> Stream Selection
    val preferredQuality: String = "1080p",
    val autoSortStreamsByQuality: Boolean = true,

    // Playback -> Up Next & Skip Segments
    val autoPlayNextEpisode: Boolean = true,
    val nextEpisodePromptSeconds: Int = 45,
    val autoSkipIntro: Boolean = true,
    val introEndSeconds: Int = 95,

    // Playback -> Interface & Gestures
    val showPlayerClockEndTime: Boolean = true,
    val enableBrightnessGesture: Boolean = true,
    val enableVolumeGesture: Boolean = true,
    val enableDoubleTapSeek: Boolean = true,

    // Playback -> Audio
    val preferredAudioLang: String = "eng",
    val nightModeAudio: Boolean = false,

    // Playback -> Subtitles
    val preferredSubtitleLang: String = "eng",
    val subtitleFontSizeSp: Float = 18f,
    val subtitleColorPreset: SubtitleColorPreset = SubtitleColorPreset.WHITE,
    val subtitleBgOpacity: Float = 0.55f,
    val subtitleDelayMs: Long = 0L,

    // Playback -> Video & Buffer
    val defaultAspectMode: AspectMode = AspectMode.FIT,
    val bufferPreset: BufferPreset = BufferPreset.BALANCED,

    // Content & Discovery + Catalog Management
    val tmdbAutoEnrich: Boolean = true,
    val tmdbApiKey: String = "",
    val showDemoFallback: Boolean = true,
    val kidsSafeFilter: Boolean = false,
    val followAddonsOrder: Boolean = false,
    val hideUnreleasedContent: Boolean = false,
    val catalogConfigs: List<CatalogRowConfig> = emptyList(),

    // Integrations (Trakt & SIMKL)
    val traktSyncEnabled: Boolean = false,
    val traktClientId: String = "",
    val traktClientSecret: String = "",
    val traktAccessToken: String = "",
    val traktUsername: String = "",
    val simklSyncEnabled: Boolean = false,
    val simklClientId: String = "",
    val autoScrobble: Boolean = true,

    // Reikai Merged Stream, Torrent, Subtitles, Archive, Layout & Controls
    val autoResolveBestStream: Boolean = false,
    val allowTorrentStreams: Boolean = true,
    val preferredStreamLangCode: String = "",
    val maxStreamQualityCap: Int = 0,
    val autoFailoverStream: Boolean = true,
    val enableOpenSubtitles: Boolean = true,
    val openSubtitlesLanguages: String = "en",
    val openSubtitlesIncludeHi: Boolean = true,
    val showArchiveFreeFilms: Boolean = true,
    val includeAdultContent: Boolean = false,
    val externalPlayerPackage: String = "",
    val layoutMode: LayoutMode = LayoutMode.AUTO,
    val enableHaptics: Boolean = true,
    val useMiniPlayer: Boolean = true,

    // Nuvio Settings Parity Additions (all backward-compatible defaults)
    val dynamicArtworkBackground: Boolean = false,
    val showCatalogAccent: Boolean = true,
    val posterWidthDp: Int = 122,
    val posterCornerRadiusDp: Int = 18,
    val showContinueWatching: Boolean = true,
    val cwUseEpisodeThumbnails: Boolean = true,
    val cwResumePromptOnLaunch: Boolean = false,
    val recentSearchesEnabled: Boolean = true,
    val rememberLastProfile: Boolean = false,
    val episodeReleaseAlertsEnabled: Boolean = false,
    val omdbApiKey: String = "",
    val mdbListApiKey: String = "",
    val animeSkipClientId: String = "",
    val showMoreLikeThis: Boolean = true,
    val blurUnwatchedEpisodes: Boolean = false,
    val showFileSizeBadges: Boolean = true,
    val reuseLastLinkEnabled: Boolean = false,
    val reuseLastLinkCacheHours: Int = 24,
    val hideTorrentStats: Boolean = false,
    val torrentProfile: String = "Balanced",
    val downloadWifiOnly: Boolean = false,
    val disabledCsPluginIds: Set<String> = emptySet(),

    // Nuvio Enhanced Controls
    val showCwReadyBadge: Boolean = true,
    val smartShelvesEnabled: Boolean = false,
    val quietHomeMode: Boolean = false,
    val heroArtworkBackdrop: Boolean = true,
    val heroCompactMetadata: Boolean = false,
    val showHeroDetailsButton: Boolean = true,
    val episodeCardsCompact: Boolean = false,
    val showPlayerStatusOverlay: Boolean = false,
    val volumeBoostEnabled: Boolean = true,
    val showNextEpisodeButton: Boolean = true,
    val hidePlayerExternalButton: Boolean = false,
    val hidePlayerPipButton: Boolean = false,
    val hidePlayerLockButton: Boolean = false,
    val hidePlayerResizeButton: Boolean = false,
    val hidePlayerSpeedButton: Boolean = false,
    val statusBarVisible: Boolean = true,
    val backgroundStreamPrefetchEnabled: Boolean = false,
    val pinnedStreamAddons: Set<String> = emptySet()
) {
    fun resolvedAccentColorHex(): Long {
        val hex = customAccentHex.trim().removePrefix("#")
        if (hex.length == 6) {
            val parsed = hex.toLongOrNull(16)
            if (parsed != null) return 0xFF000000L or parsed
        }
        return accentPreset.colorHex
    }
}

@Serializable
data class ProfileLibraryState(
    val watchlist: List<MediaItem> = emptyList(),
    val continueWatching: List<WatchProgress> = emptyList(),
    val watchedIds: Set<String> = emptySet(),
    val collections: List<CustomCollection> = emptyList(),
    val downloads: List<DownloadEntry> = emptyList()
)

@Serializable
data class NuvioBackupPayload(
    val version: Int = 1,
    val profiles: List<UserProfile> = emptyList(),
    val addons: List<InstalledAddon> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val librariesByProfile: Map<String, ProfileLibraryState> = emptyMap(),
    val csRepos: List<InstalledCsRepo> = emptyList(),
    val nuvioRepos: List<InstalledNuvioRepo> = emptyList()
)
