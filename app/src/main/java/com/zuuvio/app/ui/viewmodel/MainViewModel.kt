package com.zuuvio.app.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import coil.annotation.ExperimentalCoilApi
import coil.imageLoader
import com.zuuvio.app.data.MediaRepository
import com.zuuvio.app.data.local.AppPreferencesRepository
import com.zuuvio.app.data.local.DownloadHelper
import com.zuuvio.app.data.remote.TrackingSyncClient
import com.zuuvio.app.data.remote.TraktDeviceCodeResponse
import com.zuuvio.app.model.AppSettings
import com.zuuvio.app.model.CatalogRow
import com.zuuvio.app.model.CatalogRowConfig
import com.zuuvio.app.model.DownloadEntry
import com.zuuvio.app.model.InstalledAddon
import com.zuuvio.app.model.MediaDetail
import com.zuuvio.app.model.MediaItem
import com.zuuvio.app.model.MediaType
import com.zuuvio.app.model.PersonDetail
import com.zuuvio.app.model.ProfileLibraryState
import com.zuuvio.app.model.RowPlacement
import com.zuuvio.app.model.StreamSource
import com.zuuvio.app.model.SubtitleTrack
import com.zuuvio.app.model.UserProfile
import com.zuuvio.app.model.WatchProgress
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
    val availableStreams: List<StreamSource> = emptyList(),
    val episodesBySeason: Map<Int, List<com.zuuvio.app.model.Episode>> = emptyMap(),
    val season: Int? = null,
    val episode: Int? = null,
    val episodeTitle: String? = null,
    val startPositionMs: Long = 0L
)

class MainViewModel(
    private val prefsRepo: AppPreferencesRepository,
    private val mediaRepo: MediaRepository,
    private val trackingClient: TrackingSyncClient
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

    private val _rawHomeRows = MutableStateFlow<List<CatalogRow>>(emptyList())

    val managedCatalogConfigs: StateFlow<List<CatalogRowConfig>> = combine(
        _rawHomeRows,
        settings
    ) { rawRows, currentSettings ->
        mergeCatalogConfigs(rawRows, currentSettings)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val homeRows: StateFlow<List<CatalogRow>> = combine(
        _rawHomeRows,
        settings
    ) { rawRows, currentSettings ->
        val configs = mergeCatalogConfigs(rawRows, currentSettings)
        val rawMap = rawRows.associateBy { it.id }
        val currentYear = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)

        configs
            .filter { it.enabled }
            .mapNotNull { cfg ->
                val raw = rawMap[cfg.id] ?: return@mapNotNull null
                val filteredItems = if (currentSettings.hideUnreleasedContent) {
                    raw.items.filter { item ->
                        val y = item.year?.toIntOrNull()
                        y == null || y <= currentYear
                    }
                } else {
                    raw.items
                }
                if (filteredItems.isEmpty()) null
                else raw.copy(title = cfg.displayTitle, items = filteredItems)
            }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val heroItems: StateFlow<List<MediaItem>> = combine(
        _rawHomeRows,
        settings
    ) { rawRows, currentSettings ->
        val configs = mergeCatalogConfigs(rawRows, currentSettings)
        val rawMap = rawRows.associateBy { it.id }
        val fromHeroSources = configs
            .filter { it.enabled && it.heroSourceEnabled }
            .flatMap { cfg -> rawMap[cfg.id]?.items.orEmpty().take(4) }
            .distinctBy { it.id }
            .take(8)
        fromHeroSources.ifEmpty {
            rawRows.firstOrNull()?.items.orEmpty().take(6)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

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

    private val _selectedCatalogRow = MutableStateFlow<CatalogRow?>(null)
    val selectedCatalogRow: StateFlow<CatalogRow?> = _selectedCatalogRow.asStateFlow()

    private val _personDetail = MutableStateFlow<PersonDetail?>(null)
    val personDetail: StateFlow<PersonDetail?> = _personDetail.asStateFlow()

    private val _isPersonLoading = MutableStateFlow(false)
    val isPersonLoading: StateFlow<Boolean> = _isPersonLoading.asStateFlow()

    private val _traktDeviceCode = MutableStateFlow<TraktDeviceCodeResponse?>(null)
    val traktDeviceCode: StateFlow<TraktDeviceCodeResponse?> = _traktDeviceCode.asStateFlow()

    private val _traktAuthStatus = MutableStateFlow<String?>(null)
    val traktAuthStatus: StateFlow<String?> = _traktAuthStatus.asStateFlow()

    init {
        refreshHome()
    }

    fun refreshHome() {
        viewModelScope.launch {
            _isHomeLoading.value = true
            val currentSettings = prefsRepo.settingsFlow.first()
            val currentAddons = prefsRepo.addonsFlow.first()
            val currentProfile = activeProfile.value
            _rawHomeRows.value = mediaRepo.loadHomeCatalogs(currentSettings, currentAddons, currentProfile.isKids)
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
                preferredQuality = currentSettings.preferredQuality,
                autoSortByQuality = currentSettings.autoSortStreamsByQuality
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
            availableStreams = state.streams,
            episodesBySeason = state.detail?.episodesBySeason.orEmpty(),
            season = state.streamTargetSeason,
            episode = state.streamTargetEpisode,
            episodeTitle = state.streamTargetEpisodeTitle,
            startPositionMs = startPositionMs
        )
    }

    fun switchStreamInPlayer(stream: StreamSource) {
        val current = _activePlayback.value ?: return
        val subtitleLabel = if (current.season != null && current.episode != null) {
            "S${current.season}:E${current.episode} ${current.episodeTitle.orEmpty()}".trim()
        } else {
            stream.addonName
        }
        _activePlayback.value = current.copy(
            subtitleLabel = subtitleLabel,
            streamUrl = stream.url,
            headers = stream.headers,
            subtitles = (stream.subtitles + current.subtitles).distinctBy { it.url }
        )
    }

    fun playEpisodeFromPlayer(episode: com.zuuvio.app.model.Episode) {
        val current = _activePlayback.value ?: return
        viewModelScope.launch {
            val currentAddons = prefsRepo.addonsFlow.first()
            val currentSettings = prefsRepo.settingsFlow.first()
            val lookupId = _detailState.value.detail?.item?.imdbId ?: current.mediaId
            val (streams, subs) = mediaRepo.fetchStreams(
                mediaId = lookupId,
                type = current.type,
                season = episode.season,
                episode = episode.number,
                addons = currentAddons,
                preferredQuality = currentSettings.preferredQuality,
                autoSortByQuality = currentSettings.autoSortStreamsByQuality
            )
            val chosen = streams.firstOrNull { !it.isExternal }
            if (chosen != null) {
                _activePlayback.value = current.copy(
                    subtitleLabel = "S${episode.season}:E${episode.number} ${episode.title}",
                    streamUrl = chosen.url,
                    headers = chosen.headers,
                    subtitles = (chosen.subtitles + subs).distinctBy { it.url },
                    availableStreams = streams,
                    season = episode.season,
                    episode = episode.number,
                    episodeTitle = episode.title,
                    startPositionMs = 0L
                )
            }
        }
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
            if (positionMs.toFloat() / durationMs.toFloat() >= 0.85f) {
                prefsRepo.toggleWatched(profileId, session.mediaId, markWatched = true)
            }
        }
    }

    fun clearPlayback() {
        _activePlayback.value = null
    }

    fun toggleWatchlist(item: MediaItem) {
        viewModelScope.launch {
            val profileId = prefsRepo.activeProfileIdFlow.first()
            val wasSaved = activeLibrary.value.watchlist.any { it.id == item.id }
            prefsRepo.toggleWatchlist(profileId, item)
            val s = prefsRepo.settingsFlow.first()
            if (s.traktSyncEnabled && s.traktAccessToken.isNotBlank() && s.traktClientId.isNotBlank()) {
                trackingClient.syncWatchlistItem(s.traktClientId, s.traktAccessToken, item, add = !wasSaved)
            }
        }
    }

    fun toggleWatched(itemId: String, markWatched: Boolean? = null) {
        viewModelScope.launch {
            val profileId = prefsRepo.activeProfileIdFlow.first()
            prefsRepo.toggleWatched(profileId, itemId, markWatched)
        }
    }

    fun openCatalogRow(row: CatalogRow) {
        _selectedCatalogRow.value = row
    }

    fun openPerson(personId: Int?, fallbackName: String, fallbackUrl: String?) {
        viewModelScope.launch {
            _personDetail.value = PersonDetail(
                id = personId ?: 0,
                name = fallbackName,
                profileUrl = fallbackUrl
            )
            if (personId == null) return@launch
            val apiKey = prefsRepo.settingsFlow.first().tmdbApiKey
            if (apiKey.isBlank()) return@launch
            _isPersonLoading.value = true
            mediaRepo.loadPersonDetail(apiKey, personId)?.let { loaded ->
                _personDetail.value = loaded
            }
            _isPersonLoading.value = false
        }
    }

    fun createCollection(name: String, emoji: String) {
        viewModelScope.launch {
            val profileId = prefsRepo.activeProfileIdFlow.first()
            prefsRepo.createCollection(profileId, name, emoji)
        }
    }

    fun deleteCollection(collectionId: String) {
        viewModelScope.launch {
            val profileId = prefsRepo.activeProfileIdFlow.first()
            prefsRepo.deleteCollection(profileId, collectionId)
        }
    }

    fun toggleItemInCollection(collectionId: String, item: MediaItem) {
        viewModelScope.launch {
            val profileId = prefsRepo.activeProfileIdFlow.first()
            prefsRepo.toggleItemInCollection(profileId, collectionId, item)
        }
    }

    fun enqueueDownload(
        context: Context,
        stream: StreamSource,
        item: MediaItem,
        season: Int? = null,
        episode: Int? = null,
        episodeTitle: String? = null
    ) {
        viewModelScope.launch {
            val label = if (season != null && episode != null) {
                "${item.title} S${season}E${episode}"
            } else {
                item.title
            }
            val downloadId = DownloadHelper.enqueueVideoDownload(context, label, stream.url, stream.headers)
            val profileId = prefsRepo.activeProfileIdFlow.first()
            prefsRepo.addDownloadEntry(
                profileId,
                DownloadEntry(
                    downloadId = downloadId,
                    mediaId = item.id,
                    title = item.title,
                    subtitle = if (season != null && episode != null) "S${season}:E${episode} ${episodeTitle.orEmpty()}".trim() else stream.quality,
                    url = stream.url,
                    posterUrl = item.posterUrl,
                    backdropUrl = item.backdropUrl,
                    type = item.type
                )
            )
            _settingsMessage.value = "Download started: $label"
        }
    }

    fun removeDownload(context: Context, downloadId: Long) {
        viewModelScope.launch {
            DownloadHelper.removeDownload(context, downloadId)
            val profileId = prefsRepo.activeProfileIdFlow.first()
            prefsRepo.removeDownloadEntry(profileId, downloadId)
        }
    }

    fun playDownloadedEntry(entry: DownloadEntry, playUri: String) {
        _activePlayback.value = PlaybackSession(
            mediaId = entry.mediaId,
            type = entry.type,
            title = entry.title,
            subtitleLabel = entry.subtitle.ifBlank { "Offline Download" },
            posterUrl = entry.posterUrl,
            backdropUrl = entry.backdropUrl,
            streamUrl = playUri
        )
    }

    fun startTraktDeviceAuth() {
        viewModelScope.launch {
            val s = prefsRepo.settingsFlow.first()
            if (s.traktClientId.isBlank()) {
                _traktAuthStatus.value = "Enter your Trakt Client ID first."
                return@launch
            }
            _traktAuthStatus.value = "Requesting device code..."
            trackingClient.requestTraktDeviceCode(s.traktClientId)
                .onSuccess { res ->
                    _traktDeviceCode.value = res
                    _traktAuthStatus.value = "Enter code ${res.userCode} at ${res.verificationUrl}"
                }
                .onFailure { err ->
                    _traktAuthStatus.value = "Trakt error: ${err.message}"
                }
        }
    }

    fun pollTraktDeviceToken() {
        viewModelScope.launch {
            val code = _traktDeviceCode.value ?: return@launch
            val s = prefsRepo.settingsFlow.first()
            if (s.traktClientSecret.isBlank()) {
                _traktAuthStatus.value = "Enter your Trakt Client Secret to complete pairing."
                return@launch
            }
            _traktAuthStatus.value = "Checking authorization..."
            trackingClient.pollTraktDeviceToken(code.deviceCode, s.traktClientId, s.traktClientSecret)
                .onSuccess { token ->
                    val username = trackingClient.fetchTraktUsername(s.traktClientId, token).orEmpty()
                    prefsRepo.updateSettings(
                        s.copy(
                            traktSyncEnabled = true,
                            traktAccessToken = token,
                            traktUsername = username
                        )
                    )
                    _traktDeviceCode.value = null
                    _traktAuthStatus.value = if (username.isNotBlank()) "Connected as @$username" else "Trakt connected!"
                }
                .onFailure { err ->
                    _traktAuthStatus.value = err.message ?: "Not authorized yet — approve on trakt.tv/activate then tap Verify"
                }
        }
    }

    fun disconnectTrakt() {
        viewModelScope.launch {
            val s = prefsRepo.settingsFlow.first()
            prefsRepo.updateSettings(s.copy(traktSyncEnabled = false, traktAccessToken = "", traktUsername = ""))
            _traktDeviceCode.value = null
            _traktAuthStatus.value = "Trakt disconnected"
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
            val prev = prefsRepo.settingsFlow.first()
            prefsRepo.updateSettings(updated)
            _settingsMessage.value = "Settings saved"
            val needsReload = prev.tmdbApiKey != updated.tmdbApiKey ||
                prev.kidsSafeFilter != updated.kidsSafeFilter ||
                prev.showDemoFallback != updated.showDemoFallback
            if (needsReload) {
                refreshHome()
            }
        }
    }

    fun toggleCatalogEnabled(catalogId: String) {
        updateCatalogList { list ->
            list.map { if (it.id == catalogId) it.copy(enabled = !it.enabled) else it }
        }
    }

    fun toggleCatalogHeroSource(catalogId: String) {
        updateCatalogList { list ->
            list.map { if (it.id == catalogId) it.copy(heroSourceEnabled = !it.heroSourceEnabled) else it }
        }
    }

    fun setCatalogPlacement(catalogId: String, placement: RowPlacement) {
        updateCatalogList { list ->
            list.map { if (it.id == catalogId) it.copy(placement = placement) else it }
        }
    }

    fun renameCatalog(catalogId: String, newName: String) {
        updateCatalogList { list ->
            list.map { if (it.id == catalogId) it.copy(customDisplayName = newName.trim()) else it }
        }
    }

    fun moveCatalog(catalogId: String, delta: Int) {
        updateCatalogList { list ->
            val mutable = list.toMutableList()
            val idx = mutable.indexOfFirst { it.id == catalogId }
            val targetIdx = idx + delta
            if (idx >= 0 && targetIdx in mutable.indices) {
                val moved = mutable.removeAt(idx)
                mutable.add(targetIdx, moved)
            }
            mutable.mapIndexed { i, item -> item.copy(orderIndex = i) }
        }
    }

    fun resetCatalogConfigs() {
        viewModelScope.launch {
            val s = prefsRepo.settingsFlow.first()
            prefsRepo.updateSettings(s.copy(catalogConfigs = emptyList(), followAddonsOrder = false))
            _settingsMessage.value = "Catalog order & visibility reset"
        }
    }

    private fun updateCatalogList(transform: (List<CatalogRowConfig>) -> List<CatalogRowConfig>) {
        viewModelScope.launch {
            val s = prefsRepo.settingsFlow.first()
            val merged = mergeCatalogConfigs(_rawHomeRows.value, s)
            val updated = transform(merged).mapIndexed { idx, cfg -> cfg.copy(orderIndex = idx) }
            prefsRepo.updateSettings(s.copy(catalogConfigs = updated))
        }
    }

    private fun mergeCatalogConfigs(
        rawRows: List<CatalogRow>,
        currentSettings: AppSettings
    ): List<CatalogRowConfig> {
        val existingById = currentSettings.catalogConfigs.associateBy { it.id }
        val merged = mutableListOf<CatalogRowConfig>()

        // Preserve saved order first (unless followAddonsOrder is active)
        if (!currentSettings.followAddonsOrder) {
            currentSettings.catalogConfigs.forEach { saved ->
                val raw = rawRows.firstOrNull { it.id == saved.id }
                if (raw != null) {
                    merged += saved.copy(originalTitle = raw.title, sourceLabel = raw.sourceLabel)
                }
            }
            rawRows.forEachIndexed { idx, raw ->
                if (raw.id !in existingById) {
                    merged += CatalogRowConfig(
                        id = raw.id,
                        originalTitle = raw.title,
                        sourceLabel = raw.sourceLabel,
                        orderIndex = merged.size + idx
                    )
                }
            }
            return merged.sortedWith(
                compareBy<CatalogRowConfig>(
                    {
                        when (it.placement) {
                            RowPlacement.PIN_TOP -> 0
                            RowPlacement.DEFAULT -> 1
                            RowPlacement.PIN_BOTTOM -> 2
                        }
                    },
                    { it.orderIndex }
                )
            )
        } else {
            return rawRows.mapIndexed { idx, raw ->
                val saved = existingById[raw.id]
                saved?.copy(originalTitle = raw.title, sourceLabel = raw.sourceLabel, orderIndex = idx)
                    ?: CatalogRowConfig(
                        id = raw.id,
                        originalTitle = raw.title,
                        sourceLabel = raw.sourceLabel,
                        orderIndex = idx
                    )
            }
        }
    }

    fun resetAllSettings() {
        viewModelScope.launch {
            prefsRepo.updateSettings(AppSettings())
            _settingsMessage.value = "All settings reset to defaults"
            refreshHome()
        }
    }

    class Factory(
        private val prefsRepo: AppPreferencesRepository,
        private val mediaRepo: MediaRepository,
        private val trackingClient: TrackingSyncClient
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(prefsRepo, mediaRepo, trackingClient) as T
        }
    }
}
