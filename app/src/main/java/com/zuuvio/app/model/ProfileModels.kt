package com.zuuvio.app.model

import kotlinx.serialization.Serializable

@Serializable
enum class AccentPreset(val label: String, val colorHex: Long) {
    VIOLET("Zuuvio Violet", 0xFF7C4DFF),
    CYAN("Electric Cyan", 0xFF00B8D4),
    CRIMSON("Cinema Red", 0xFFE50914),
    EMERALD("Emerald", 0xFF00C853),
    AMBER("Amber Gold", 0xFFFFAB00)
}

@Serializable
enum class CardStyle(val label: String) {
    POSTER("Poster (2:3)"),
    LANDSCAPE("Landscape (16:9)")
}

@Serializable
enum class SubtitleColorPreset(val label: String, val colorInt: Int) {
    WHITE("White", 0xFFFFFFFF.toInt()),
    YELLOW("Yellow", 0xFFFFEB3B.toInt()),
    CYAN("Cyan", 0xFF00E5FF.toInt())
}

@Serializable
data class UserProfile(
    val id: String,
    val name: String,
    val avatarEmoji: String = "🎬",
    val accentColorHex: Long = 0xFF7C4DFF,
    val isKids: Boolean = false
)

@Serializable
data class AppSettings(
    // Appearance & Layout
    val accentPreset: AccentPreset = AccentPreset.VIOLET,
    val showHeroBanner: Boolean = true,
    val cardStyle: CardStyle = CardStyle.POSTER,
    val showRatingBadges: Boolean = true,
    val enableBlurEffects: Boolean = true,

    // Playback & Player
    val preferredQuality: String = "1080p",
    val preferredAudioLang: String = "eng",
    val autoPlayNextEpisode: Boolean = true,
    val seekIntervalSeconds: Int = 10,
    val defaultPlaybackSpeed: Float = 1.0f,
    val hardwareAcceleration: Boolean = true,
    val enablePip: Boolean = true,
    val useExternalPlayer: Boolean = false,
    val autoSkipIntro: Boolean = true,

    // Subtitles
    val preferredSubtitleLang: String = "eng",
    val subtitleFontSizeSp: Float = 18f,
    val subtitleColorPreset: SubtitleColorPreset = SubtitleColorPreset.WHITE,
    val subtitleBgOpacity: Float = 0.55f,
    val subtitleDelayMs: Long = 0L,

    // Catalogs & TMDB Enrichment
    val tmdbAutoEnrich: Boolean = true,
    val tmdbApiKey: String = "",
    val showDemoFallback: Boolean = true,
    val kidsSafeFilter: Boolean = false,

    // Trakt & SIMKL Sync
    val traktSyncEnabled: Boolean = false,
    val traktClientId: String = "",
    val simklSyncEnabled: Boolean = false,
    val simklClientId: String = "",
    val autoScrobble: Boolean = true
)

@Serializable
data class ProfileLibraryState(
    val watchlist: List<MediaItem> = emptyList(),
    val continueWatching: List<WatchProgress> = emptyList()
)

@Serializable
data class NuvioBackupPayload(
    val version: Int = 1,
    val profiles: List<UserProfile> = emptyList(),
    val addons: List<InstalledAddon> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val librariesByProfile: Map<String, ProfileLibraryState> = emptyMap()
)
