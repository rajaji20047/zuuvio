package com.nuvio.clone.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import coil.annotation.ExperimentalCoilApi
import coil.imageLoader
import com.nuvio.clone.data.MediaRepository
import com.nuvio.clone.data.local.AppPreferencesRepository
import com.nuvio.clone.model.AppSettings
import com.nuvio.clone.model.CatalogRow
import com.nuvio.clone.model.InstalledAddon
import com.nuvio.clone.model.MediaDetail
import com.nuvio.clone.model.MediaItem
import com.nuvio.clone.model.MediaType
import com.nuvio.clone.model.ProfileLibraryState
import com.nuvio.clone.model.StreamSource
import com.nuvio.clone.model.SubtitleTrack
import com.nuvio.clone.model.UserProfile
import com.nuvio.clone.model.WatchProgress
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DetailUiState(
    val isLoading: Boolean = false,
    val detail: MediaDetail? = null,
    val selectedSeason: Int = 1,
    val isLoadingStreams: Boolean = false,
    val streams: List<StreamSource> = emptyList(),
    val subtitles: List<SubtitleTrack> = emptyList(),
    val streamTargetLabel: String = "",
    val streamTargetSeason: Int? = null,
    val streamTargetEpisode: Int? = null,
    val streamTargetEpisodeTitle: String? = null
)

data class PlaybackSession(
    val mediaId: String,
    val type: MediaType,
    val title: String,
    val subtitleLabel: String,
    val posterUrl: String?,
    val backdropUrl: String?,
    val streamUrl: String,
    val headers: Map<String, String> = emptyMap(),
    val subtitles: List<SubtitleTrack> = emptyList(),
    val season: Int? = null,
    val episode: Int? = null,
    val episodeTitle: String? = null,
    val startPositionMs: Long = 0L
)

class MainViewModel(
    private val prefsRepo: AppPreferencesRepository,
    private val mediaRepo: MediaRepository
) : ViewModel() {

    val profiles: StateFlow<List<UserProfile>> = prefsRepo.profilesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppPreferencesRepository.defaultProfiles())

    val activeProfile: StateFlow<UserProfile> = combine(
        prefsRepo.profilesFlow,
        prefsRepo.activeProfileIdFlow
    ) { list, activeId ->
        list.firstOrNull { it.id == activeId } ?: list.first()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppPreferencesRepository.defaultProfiles().first())

    val addons: StateFlow<List<InstalledAddon>> = prefsRepo.addonsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppPreferencesRepository.defaultAddons())

    val settings: StateFlow<AppSettings> = prefsRepo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    val activeLibrary: StateFlow<ProfileLibraryState> = combine(
        prefsRepo.librariesMapFlow,
        prefsRepo.activeProfileIdFlow
    ) { map, activeId ->
        map[activeId] ?: ProfileLibraryState()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ProfileLibraryState())

    private val _homeRows = MutableStateFlow<List<CatalogRow>>(emptyList())
    val homeRows: StateFlow<List<CatalogRow>> = _homeRows.asStateFlow()

    private val _isHomeLoading = MutableStateFlow(true)
    val isHomeLoading: StateFlow<Boolean> = _isHomeLoading.asStateFlow()

    private val _searchResults = MutableStateFlow<List<MediaItem>>(emptyList())
    val searchResults: StateFlow<List<MediaItem>> = _searchResults.asStateFlow()

    private val _isSearching = MutableStateFlow(false)
    val isSearching: StateFlow<Boolean> = _isSearching.asStateFlow()

    private val _detailState = MutableStateFlow(DetailUiState())
    val detailState: StateFlow<DetailUiState> = _detailState.asStateFlow()

    private val _activePlayback = MutableStateFlow<PlaybackSession?>(null)
    val activePlayback: StateFlow<PlaybackSession?> = _activePlayback.asStateFlow()

    private val _addonMessage = MutableStateFlow<String?>(null)
    val addonMessage: StateFlow<String?> = _addonMessage.asStateFlow()

    private val _settingsMessage = MutableStateFlow<String?>(null)
    val settingsMessage: StateFlow<String?> = _settingsMessage.asStateFlow()

    private val _exportedBackupJson = MutableStateFlow<String?>(null)
    val exportedBackupJson: StateFlow<String?> = _exportedBackupJson.asStateFlow()

    init {
        refreshHome()
    }

    fun refreshHome() {
        viewModelScope.launch {
            _isHomeLoading.value = true
            val currentSettings = prefsRepo.settingsFlow.first()
            val currentAddons = prefsRepo.addonsFlow.first()
            val currentProfile = activeProfile.value
            _homeRows.value = mediaRepo.loadHomeCatalogs(currentSettings, currentAddons, currentProfile.isKids)
            _isHomeLoading.value = false
        }
    }

    fun search(query: String) {
        viewModelScope.launch {
            if (query.isBlank()) {
                _searchResults.value = emptyList()
                return@launch
            }
            _isSearching.value = true
            val currentSettings = prefsRepo.settingsFlow.first()
            val currentAddons = prefsRepo.addonsFlow.first()
            _searchResults.value = mediaRepo.search(query, currentSettings, currentAddons, activeProfile.value.isKids)
            _isSearching.value = false
        }
    }

    fun openDetail(item: MediaItem) {
        viewModelScope.launch {
            _detailState.value = DetailUiState(isLoading = true, detail = MediaDetail(item = item))
            val currentSettings = prefsRepo.settingsFlow.first()
            val currentAddons = prefsRepo.addonsFlow.first()
            val loaded = mediaRepo.loadDetail(item, currentSettings, currentAddons)
            val firstSeason = loaded.episodesBySeason.keys.minOrNull() ?: 1
            _detailState.value = DetailUiState(
                isLoading = false,
                detail = loaded,
                selectedSeason = firstSeason
            )
        }
    }

    fun selectSeason(season: Int) {
        _detailState.update { it.copy(selectedSeason = season) }
    }

    fun fetchStreamsForMovie() {
        val detail = _detailState.value.detail ?: return
        fetchStreamsInternal(
            mediaId = detail.item.imdbId ?: detail.item.id,
            type = detail.item.type,
            label = detail.item.title,
            season = null,
            episode = null,
            episodeTitle = null
        )
    }

    fun fetchStreamsForEpisode(season: Int, episodeNumber: Int, episodeTitle: String) {
        val detail = _detailState.value.detail ?: return
        fetchStreamsInternal(
            mediaId = detail.item.imdbId ?: detail.item.id,
            type = detail.item.type,
            label = "${detail.item.title} • S${season}E${episodeNumber}",
            season = season,
            episode = episodeNumber,
            episodeTitle = episodeTitle
        )
    }

    private fun fetchStreamsInternal(
        mediaId: String,
        type: MediaType,
        label: String,
        season: Int?,
        episode: Int?,
        episodeTitle: String?
    ) {
        viewModelScope.launch {
            _detailState.update {
                it.copy(
                    isLoadingStreams = true,
                    streams = emptyList(),
                    subtitles = emptyList(),
                    streamTargetLabel = label,
                    streamTargetSeason = season,
                    streamTargetEpisode = episode,
                    streamTargetEpisodeTitle = episodeTitle
                )
            }
            val currentAddons = prefsRepo.addonsFlow.first()
            val currentSettings = prefsRepo.settingsFlow.first()
            val (streams, subs) = mediaRepo.fetchStreams(
                mediaId = mediaId,
                type = type,
                season = season,
                episode = episode,
                addons = currentAddons,
                preferredQuality = currentSettings.preferredQuality
            )
            _detailState.update {
                it.copy(
                    isLoadingStreams = false,
                    streams = streams,
                    subtitles = subs
                )
            }
        }
    }

    fun startPlayback(stream: StreamSource, startPositionMs: Long = 0L) {
        val state = _detailState.value
        val item = state.detail?.item ?: return
        val combinedSubtitles = (stream.subtitles + state.subtitles).distinctBy { it.url }
        val subtitleLabel = if (state.streamTargetSeason != null && state.streamTargetEpisode != null) {
            "S${state.streamTargetSeason}:E${state.streamTargetEpisode} ${state.streamTargetEpisodeTitle.orEmpty()}".trim()
        } else {
            stream.addonName
        }

        _activePlayback.value = PlaybackSession(
            mediaId = item.id,
            type = item.type,
            title = item.title,
            subtitleLabel = subtitleLabel,
            posterUrl = item.posterUrl,
            backdropUrl = item.backdropUrl,
            streamUrl = stream.url,
            headers = stream.headers,
            subtitles = combinedSubtitles,
            season = state.streamTargetSeason,
            episode = state.streamTargetEpisode,
            episodeTitle = state.streamTargetEpisodeTitle,
            startPositionMs = startPositionMs
        )
    }

    fun resumeWatchProgress(progress: WatchProgress) {
        val url = progress.streamUrl ?: return
        val subtitleLabel = if (progress.season != null && progress.episode != null) {
            "S${progress.season}:E${progress.episode} ${progress.episodeTitle.orEmpty()}".trim()
        } else {
            "Resume"
        }
        _activePlayback.value = PlaybackSession(
            mediaId = progress.mediaId,
            type = progress.type,
            title = progress.title,
            subtitleLabel = subtitleLabel,
            posterUrl = progress.posterUrl,
            backdropUrl = progress.backdropUrl,
            streamUrl = url,
            season = progress.season,
            episode = progress.episode,
            episodeTitle = progress.episodeTitle,
            startPositionMs = progress.positionMs
        )
    }

    fun savePlaybackProgress(positionMs: Long, durationMs: Long) {
        val session = _activePlayback.value ?: return
        if (durationMs <= 0L) return
        viewModelScope.launch {
            val profileId = prefsRepo.activeProfileIdFlow.first()
            prefsRepo.saveWatchProgress(
                profileId = profileId,
                progress = WatchProgress(
                    mediaId = session.mediaId,
                    type = session.type,
                    title = session.title,
                    posterUrl = session.posterUrl,
                    backdropUrl = session.backdropUrl,
                    season = session.season,
                    episode = session.episode,
                    episodeTitle = session.episodeTitle,
                    positionMs = positionMs,
                    durationMs = durationMs,
                    streamUrl = session.streamUrl
                )
            )
        }
    }

    fun clearPlayback() {
        _activePlayback.value = null
    }

    fun toggleWatchlist(item: MediaItem) {
        viewModelScope.launch {
            val profileId = prefsRepo.activeProfileIdFlow.first()
            prefsRepo.toggleWatchlist(profileId, item)
        }
    }

    fun removeProgress(mediaId: String) {
        viewModelScope.launch {
            val profileId = prefsRepo.activeProfileIdFlow.first()
            prefsRepo.removeWatchProgress(profileId, mediaId)
        }
    }

    fun clearWatchHistory() {
        viewModelScope.launch {
            val profileId = prefsRepo.activeProfileIdFlow.first()
            prefsRepo.clearWatchHistory(profileId)
            _settingsMessage.value = "Watch history cleared for ${activeProfile.value.name}"
        }
    }

    @OptIn(ExperimentalCoilApi::class)
    fun clearImageCache(context: Context) {
        context.imageLoader.memoryCache?.clear()
        context.imageLoader.diskCache?.clear()
        _settingsMessage.value = "Image cache cleared"
    }

    fun exportBackup() {
        viewModelScope.launch {
            _exportedBackupJson.value = prefsRepo.exportBackupJson()
        }
    }

    fun clearExportedBackup() {
        _exportedBackupJson.value = null
    }

    fun importBackup(rawJson: String) {
        viewModelScope.launch {
            prefsRepo.importBackupJson(rawJson)
                .onSuccess {
                    _settingsMessage.value = "Backup restored (${it.addons.size} addons, ${it.profiles.size} profiles)"
                    refreshHome()
                }
                .onFailure { err ->
                    _settingsMessage.value = "Backup import failed: ${err.message ?: "Invalid JSON"}"
                }
        }
    }

    fun clearSettingsMessage() {
        _settingsMessage.value = null
    }

    fun selectProfile(profileId: String) {
        viewModelScope.launch {
            prefsRepo.setActiveProfile(profileId)
            refreshHome()
        }
    }

    fun addProfile(name: String, emoji: String, accentHex: Long, isKids: Boolean) {
        viewModelScope.launch {
            prefsRepo.addProfile(name, emoji, accentHex, isKids)
            refreshHome()
        }
    }

    fun deleteProfile(profileId: String) {
        viewModelScope.launch { prefsRepo.deleteProfile(profileId) }
    }

    fun installAddon(manifestUrl: String) {
        viewModelScope.launch {
            _addonMessage.value = null
            val result = mediaRepo.installAddon(manifestUrl)
            result.onSuccess { addon ->
                prefsRepo.upsertAddon(addon)
                _addonMessage.value = "Installed ${addon.manifest.name} v${addon.manifest.version}"
                refreshHome()
            }.onFailure { err ->
                _addonMessage.value = "Failed to install addon: ${err.message ?: "Invalid manifest"}"
            }
        }
    }

    fun toggleAddon(manifestUrl: String, enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.toggleAddon(manifestUrl, enabled)
            refreshHome()
        }
    }

    fun removeAddon(manifestUrl: String) {
        viewModelScope.launch {
            prefsRepo.removeAddon(manifestUrl)
            refreshHome()
        }
    }

    fun saveSettings(updated: AppSettings) {
        viewModelScope.launch {
            prefsRepo.updateSettings(updated)
            _settingsMessage.value = "Settings saved"
            refreshHome()
        }
    }

    class Factory(
        private val prefsRepo: AppPreferencesRepository,
        private val mediaRepo: MediaRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(prefsRepo, mediaRepo) as T
        }
    }
}
