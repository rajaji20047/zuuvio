package com.zuuvio.app.ui.viewmodel

import android.content.Context
import android.webkit.CookieManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import coil.annotation.ExperimentalCoilApi
import coil.imageLoader
import com.zuuvio.app.data.MediaRepository
import com.zuuvio.app.data.local.AppPreferencesRepository
import com.zuuvio.app.data.local.DownloadHelper
import com.zuuvio.app.data.reikai.CrashGuard
import com.zuuvio.app.data.reikai.DiscoveryFeeds
import com.zuuvio.app.data.reikai.OsSubtitle
import com.zuuvio.app.data.reikai.PinGuard
import com.zuuvio.app.data.reikai.ProfileLock
import com.zuuvio.app.data.reikai.SourceHealth
import com.zuuvio.app.data.reikai.StreamLang
import com.zuuvio.app.data.reikai.YouTubeTrailer
import com.zuuvio.app.data.reikai.ZuuvioHaptics
import com.zuuvio.app.data.reikai.ZuuvioLayout
import com.zuuvio.app.data.remote.TrackingSyncClient
import com.zuuvio.app.data.remote.TraktDeviceCodeResponse
import com.zuuvio.app.model.AppSettings
import com.zuuvio.app.model.CatalogRow
import com.zuuvio.app.model.CatalogRowConfig
import com.zuuvio.app.model.CsPluginInfo
import com.zuuvio.app.model.DownloadEntry
import com.zuuvio.app.model.InstalledAddon
import com.zuuvio.app.model.InstalledCsRepo
import com.zuuvio.app.model.InstalledNuvioRepo
import com.zuuvio.app.model.MediaDetail
import com.zuuvio.app.model.MediaItem
import com.zuuvio.app.model.MediaType
import com.zuuvio.app.model.NuvioScraperInfo
import com.zuuvio.app.model.PersonDetail
import com.zuuvio.app.model.ProfileLibraryState
import com.zuuvio.app.model.RowPlacement
import com.zuuvio.app.model.SkipSegment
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
    val streamTargetEpisodeTitle: String? = null,
    val autoResolveStatus: String? = null
)

data class PlaybackSession(
    val mediaId: String,
    val type: MediaType,
    val title: String,
    val titleLogoUrl: String? = null,
    val subtitleLabel: String,
    val posterUrl: String?,
    val backdropUrl: String?,
    val streamUrl: String,
    val addonName: String = "",
    val isTorrent: Boolean = false,
    val fileIdx: Int? = null,
    val imdbId: String? = null,
    val tmdbId: Int? = null,
    val headers: Map<String, String> = emptyMap(),
    val subtitles: List<SubtitleTrack> = emptyList(),
    val availableStreams: List<StreamSource> = emptyList(),
    val episodesBySeason: Map<Int, List<com.zuuvio.app.model.Episode>> = emptyMap(),
    val season: Int? = null,
    val episode: Int? = null,
    val episodeTitle: String? = null,
    val startPositionMs: Long = 0L,
    val skipSegments: List<SkipSegment> = emptyList()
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

    val csRepos: StateFlow<List<InstalledCsRepo>> = prefsRepo.csReposFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val nuvioRepos: StateFlow<List<InstalledNuvioRepo>> = prefsRepo.nuvioReposFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<AppSettings> = prefsRepo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    val activeLibrary: StateFlow<ProfileLibraryState> = combine(
        prefsRepo.librariesMapFlow,
        prefsRepo.activeProfileIdFlow
    ) { map, activeId ->
        map[activeId] ?: ProfileLibraryState()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ProfileLibraryState())

    private val _rawHomeRows = MutableStateFlow<List<CatalogRow>>(emptyList())
    private val _heroLogoUrls = MutableStateFlow<Map<String, String>>(emptyMap())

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
        settings,
        _heroLogoUrls
    ) { rawRows, currentSettings, logos ->
        val configs = mergeCatalogConfigs(rawRows, currentSettings)
        val rawMap = rawRows.associateBy { it.id }
        val fromHeroSources = configs
            .filter { it.enabled && it.heroSourceEnabled }
            .flatMap { cfg -> rawMap[cfg.id]?.items.orEmpty().take(4) }
            .distinctBy { it.id }
            .take(8)
        val picked = fromHeroSources.ifEmpty {
            rawRows.firstOrNull()?.items.orEmpty().take(6)
        }
        picked.map { item ->
            val resolvedLogo = item.logoUrl ?: logos[item.id]
            if (resolvedLogo != null && resolvedLogo != item.logoUrl) item.copy(logoUrl = resolvedLogo) else item
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _isHomeLoading = MutableStateFlow(true)
    val isHomeLoading: StateFlow<Boolean> = _isHomeLoading.asStateFlow()

    private val _searchResults = MutableStateFlow<List<MediaItem>>(emptyList())
    val searchResults: StateFlow<List<MediaItem>> = _searchResults.asStateFlow()

    private val _isSearching = MutableStateFlow(false)
    val isSearching: StateFlow<Boolean> = _isSearching.asStateFlow()
    private var searchJob: kotlinx.coroutines.Job? = null

    private val _detailState = MutableStateFlow(DetailUiState())
    val detailState: StateFlow<DetailUiState> = _detailState.asStateFlow()

    private val _activePlayback = MutableStateFlow<PlaybackSession?>(null)
    val activePlayback: StateFlow<PlaybackSession?> = _activePlayback.asStateFlow()

    private val _lastUsedStreamUrl = MutableStateFlow<String?>(null)
    val lastUsedStreamUrl: StateFlow<String?> = _lastUsedStreamUrl.asStateFlow()

    private val _lastUsedStreamAddon = MutableStateFlow<String?>(null)
    val lastUsedStreamAddon: StateFlow<String?> = _lastUsedStreamAddon.asStateFlow()

    private val _addonMessage = MutableStateFlow<String?>(null)
    val addonMessage: StateFlow<String?> = _addonMessage.asStateFlow()

    private val _settingsMessage = MutableStateFlow<String?>(null)
    val settingsMessage: StateFlow<String?> = _settingsMessage.asStateFlow()
    private var settingsBannerJob: kotlinx.coroutines.Job? = null

    private fun showSettingsBanner(msg: String) {
        settingsBannerJob?.cancel()
        _settingsMessage.value = msg
        settingsBannerJob = viewModelScope.launch {
            kotlinx.coroutines.delay(2200L)
            if (_settingsMessage.value == msg) _settingsMessage.value = null
        }
    }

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

    private val _isPlayerMinimized = MutableStateFlow(false)
    val isPlayerMinimized: StateFlow<Boolean> = _isPlayerMinimized.asStateFlow()

    private val _csPluginsByRepo = MutableStateFlow<Map<String, List<CsPluginInfo>>>(emptyMap())
    val csPluginsByRepo: StateFlow<Map<String, List<CsPluginInfo>>> = _csPluginsByRepo.asStateFlow()

    private val _nuvioScrapersByRepo = MutableStateFlow<Map<String, List<NuvioScraperInfo>>>(emptyMap())
    val nuvioScrapersByRepo: StateFlow<Map<String, List<NuvioScraperInfo>>> = _nuvioScrapersByRepo.asStateFlow()

    private val _installedCsIds = MutableStateFlow<Set<String>>(emptySet())
    val installedCsIds: StateFlow<Set<String>> = _installedCsIds.asStateFlow()

    val csLoadedVersion: StateFlow<Int> = mediaRepo.csHost.loadedVersion

    private val _installedNuvioIds = MutableStateFlow<Set<String>>(emptySet())
    val installedNuvioIds: StateFlow<Set<String>> = _installedNuvioIds.asStateFlow()

    private val _openSubResults = MutableStateFlow<List<OsSubtitle>>(emptyList())
    val openSubResults: StateFlow<List<OsSubtitle>> = _openSubResults.asStateFlow()

    private val _isSearchingOpenSubs = MutableStateFlow(false)
    val isSearchingOpenSubs: StateFlow<Boolean> = _isSearchingOpenSubs.asStateFlow()

    private val _resolvedTrailer = MutableStateFlow<YouTubeTrailer.Source?>(null)
    val resolvedTrailer: StateFlow<YouTubeTrailer.Source?> = _resolvedTrailer.asStateFlow()

    private val _isResolvingTrailer = MutableStateFlow(false)
    val isResolvingTrailer: StateFlow<Boolean> = _isResolvingTrailer.asStateFlow()

    init {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            runCatching { mediaRepo.csHost.ensureLoaded() }
            refreshInstalledPluginSets()
        }
        refreshHome()
    }

    fun refreshHome() {
        viewModelScope.launch {
            _isHomeLoading.value = true
            val currentSettings = prefsRepo.settingsFlow.first()
            val currentAddons = prefsRepo.addonsFlow.first()
            val currentProfile = activeProfile.value
            val loadedRows = mediaRepo.loadHomeCatalogs(currentSettings, currentAddons, currentProfile.isKids)
            _rawHomeRows.value = loadedRows
            _isHomeLoading.value = false

            // Background-enrich Hero title logos without blocking Home rendering
            viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                val configs = mergeCatalogConfigs(loadedRows, currentSettings)
                val rowMap = loadedRows.associateBy { it.id }
                val candidates = configs
                    .filter { it.enabled && it.heroSourceEnabled }
                    .flatMap { cfg -> rowMap[cfg.id]?.items.orEmpty().take(4) }
                    .distinctBy { it.id }
                    .take(10)
                    .ifEmpty { loadedRows.firstOrNull()?.items.orEmpty().take(6) }
                candidates.forEach { cand ->
                    if (cand.id !in _heroLogoUrls.value && cand.logoUrl == null) {
                        launch {
                            val url = runCatching { mediaRepo.resolveLogoUrl(cand, currentSettings) }.getOrNull()
                            if (!url.isNullOrBlank()) {
                                _heroLogoUrls.update { it + (cand.id to url) }
                            }
                        }
                    }
                }
            }
        }
    }

    fun search(query: String, immediate: Boolean = false) {
        searchJob?.cancel()
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            _isSearching.value = false
            _searchResults.value = emptyList()
            return
        }
        searchJob = viewModelScope.launch {
            _isSearching.value = true
            if (!immediate) {
                kotlinx.coroutines.delay(320L)
            }
            val currentSettings = prefsRepo.settingsFlow.first()
            val currentAddons = prefsRepo.addonsFlow.first()
            _searchResults.value = mediaRepo.search(trimmed, currentSettings, currentAddons, activeProfile.value.isKids)
            _isSearching.value = false
        }
    }

    fun openDetail(item: MediaItem) {
        val enrichedItem = item.copy(logoUrl = item.logoUrl ?: _heroLogoUrls.value[item.id])
        viewModelScope.launch {
            _detailState.value = DetailUiState(isLoading = true, detail = MediaDetail(item = enrichedItem))
            val currentSettings = prefsRepo.settingsFlow.first()
            val currentAddons = prefsRepo.addonsFlow.first()
            val loaded = mediaRepo.loadDetail(enrichedItem, currentSettings, currentAddons)
            val firstSeason = loaded.episodesBySeason.keys.minOrNull() ?: 1
            _detailState.value = DetailUiState(
                isLoading = false,
                detail = loaded,
                selectedSeason = firstSeason
            )
            if (currentSettings.backgroundStreamPrefetchEnabled) {
                if (loaded.item.type == MediaType.SERIES) {
                    val firstEp = loaded.episodesBySeason[firstSeason]?.firstOrNull()
                    if (firstEp != null) {
                        fetchStreamsForEpisode(firstEp.season, firstEp.number, firstEp.title)
                    }
                } else {
                    fetchStreamsForMovie()
                }
            }
        }
    }

    fun selectSeason(season: Int) {
        _detailState.update { it.copy(selectedSeason = season) }
    }

    fun fetchStreamsForMovie(lang: StreamLang? = null, onAutoPlayReady: (() -> Unit)? = null) {
        val detail = _detailState.value.detail ?: return
        fetchStreamsInternal(
            item = detail.item,
            mediaId = detail.item.imdbId ?: detail.item.id,
            type = detail.item.type,
            label = detail.item.title,
            season = null,
            episode = null,
            episodeTitle = null,
            langOverride = lang,
            onAutoPlayReady = onAutoPlayReady
        )
    }

    fun fetchStreamsForEpisode(
        season: Int,
        episodeNumber: Int,
        episodeTitle: String,
        lang: StreamLang? = null,
        onAutoPlayReady: (() -> Unit)? = null
    ) {
        val detail = _detailState.value.detail ?: return
        fetchStreamsInternal(
            item = detail.item,
            mediaId = detail.item.imdbId ?: detail.item.id,
            type = detail.item.type,
            label = "${detail.item.title} • S${season}E${episodeNumber}",
            season = season,
            episode = episodeNumber,
            episodeTitle = episodeTitle,
            langOverride = lang,
            onAutoPlayReady = onAutoPlayReady
        )
    }

    fun refreshCurrentStreams() {
        val state = _detailState.value
        val s = state.streamTargetSeason
        val e = state.streamTargetEpisode
        if (s != null && e != null) {
            fetchStreamsForEpisode(
                season = s,
                episodeNumber = e,
                episodeTitle = state.streamTargetEpisodeTitle.orEmpty()
            )
        } else {
            fetchStreamsForMovie()
        }
    }

    private fun fetchStreamsInternal(
        item: MediaItem,
        mediaId: String,
        type: MediaType,
        label: String,
        season: Int?,
        episode: Int?,
        episodeTitle: String?,
        langOverride: StreamLang? = null,
        onAutoPlayReady: (() -> Unit)? = null
    ) {
        viewModelScope.launch(CrashGuard.handler) {
            val currentSettings = prefsRepo.settingsFlow.first()
            val selectedLang = langOverride ?: StreamLang.of(currentSettings.preferredStreamLangCode)
            _detailState.update {
                it.copy(
                    isLoadingStreams = true,
                    streams = emptyList(),
                    subtitles = emptyList(),
                    streamTargetLabel = label,
                    streamTargetSeason = season,
                    streamTargetEpisode = episode,
                    streamTargetEpisodeTitle = episodeTitle,
                    autoResolveStatus = if (currentSettings.autoResolveBestStream && onAutoPlayReady != null) "Searching sources..." else null
                )
            }
            val currentAddons = prefsRepo.addonsFlow.first()
            val episodeDataId = if (season != null && episode != null) {
                _detailState.value.detail?.episodesBySeason?.get(season)
                    ?.firstOrNull { it.number == episode }?.id
            } else null
            val (streams, subs) = mediaRepo.fetchStreams(
                item = item,
                mediaId = mediaId,
                type = type,
                season = season,
                episode = episode,
                addons = currentAddons,
                settings = currentSettings,
                streamLang = selectedLang,
                directEpisodeDataId = episodeDataId
            )
            _detailState.update {
                it.copy(
                    isLoadingStreams = false,
                    streams = streams,
                    subtitles = subs,
                    autoResolveStatus = null
                )
            }
            if (currentSettings.autoResolveBestStream && onAutoPlayReady != null && streams.isNotEmpty()) {
                _detailState.update { it.copy(autoResolveStatus = "Probing best stream...") }
                val best = mediaRepo.resolveBestStream(streams)
                _detailState.update { it.copy(autoResolveStatus = null) }
                if (best != null) {
                    startPlayback(best)
                    onAutoPlayReady()
                }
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

        _isPlayerMinimized.value = false
        val session = PlaybackSession(
            mediaId = item.id,
            type = item.type,
            title = item.title,
            titleLogoUrl = item.logoUrl ?: _heroLogoUrls.value[item.id],
            subtitleLabel = subtitleLabel,
            posterUrl = item.posterUrl,
            backdropUrl = item.backdropUrl,
            streamUrl = stream.url,
            addonName = stream.addonName,
            isTorrent = stream.isTorrent || stream.url.startsWith("magnet:", true),
            fileIdx = stream.fileIdx,
            imdbId = item.imdbId,
            tmdbId = item.tmdbId,
            headers = stream.headers,
            subtitles = combinedSubtitles,
            availableStreams = state.streams,
            episodesBySeason = state.detail?.episodesBySeason.orEmpty(),
            season = state.streamTargetSeason,
            episode = state.streamTargetEpisode,
            episodeTitle = state.streamTargetEpisodeTitle,
            startPositionMs = startPositionMs
        )
        _lastUsedStreamUrl.value = stream.url
        _lastUsedStreamAddon.value = stream.addonName
        _activePlayback.value = session
        loadSkipSegmentsForSession(session)
    }

    fun switchStreamInPlayer(stream: StreamSource, preservePositionMs: Long? = null) {
        val current = _activePlayback.value ?: return
        val subtitleLabel = if (current.season != null && current.episode != null) {
            "S${current.season}:E${current.episode} ${current.episodeTitle.orEmpty()}".trim()
        } else {
            stream.addonName
        }
        _lastUsedStreamUrl.value = stream.url
        _lastUsedStreamAddon.value = stream.addonName
        _activePlayback.value = current.copy(
            subtitleLabel = subtitleLabel,
            streamUrl = stream.url,
            addonName = stream.addonName,
            isTorrent = stream.isTorrent || stream.url.startsWith("magnet:", true),
            fileIdx = stream.fileIdx,
            headers = stream.headers,
            subtitles = (stream.subtitles + current.subtitles).distinctBy { it.url },
            startPositionMs = preservePositionMs ?: current.startPositionMs
        )
    }

    fun failoverNextStream(currentPositionMs: Long): StreamSource? {
        val current = _activePlayback.value ?: return null
        SourceHealth.markBadUrl(current.streamUrl)
        if (current.addonName.isNotBlank()) SourceHealth.recordPlayback(current.addonName, ok = false)
        val next = current.availableStreams.firstOrNull { candidate ->
            !candidate.isExternal && candidate.url != current.streamUrl && !SourceHealth.isBad(candidate.url)
        } ?: return null
        switchStreamInPlayer(next, preservePositionMs = currentPositionMs)
        return next
    }

    fun markStreamHealthy(addonName: String) {
        if (addonName.isNotBlank()) SourceHealth.recordPlayback(addonName, ok = true)
    }

    fun minimizePlayer() {
        if (_activePlayback.value != null) _isPlayerMinimized.value = true
    }

    fun expandPlayer() {
        _isPlayerMinimized.value = false
    }

    fun playEpisodeFromPlayer(episode: com.zuuvio.app.model.Episode) {
        val current = _activePlayback.value ?: return
        viewModelScope.launch(CrashGuard.handler) {
            val currentAddons = prefsRepo.addonsFlow.first()
            val currentSettings = prefsRepo.settingsFlow.first()
            val detailItem = _detailState.value.detail?.item ?: MediaItem(
                id = current.mediaId,
                title = current.title,
                type = current.type,
                posterUrl = current.posterUrl,
                backdropUrl = current.backdropUrl,
                imdbId = current.imdbId,
                tmdbId = current.tmdbId
            )
            val lookupId = detailItem.imdbId ?: current.mediaId
            val (streams, subs) = mediaRepo.fetchStreams(
                item = detailItem,
                mediaId = lookupId,
                type = current.type,
                season = episode.season,
                episode = episode.number,
                addons = currentAddons,
                settings = currentSettings,
                directEpisodeDataId = episode.id
            )
            val chosen = mediaRepo.resolveBestStream(streams) ?: streams.firstOrNull { !it.isExternal }
            if (chosen != null) {
                val updated = current.copy(
                    titleLogoUrl = current.titleLogoUrl ?: detailItem.logoUrl ?: _heroLogoUrls.value[detailItem.id],
                    subtitleLabel = "S${episode.season}:E${episode.number} ${episode.title}",
                    streamUrl = chosen.url,
                    addonName = chosen.addonName,
                    isTorrent = chosen.isTorrent || chosen.url.startsWith("magnet:", true),
                    fileIdx = chosen.fileIdx,
                    headers = chosen.headers,
                    subtitles = (chosen.subtitles + subs).distinctBy { it.url },
                    availableStreams = streams,
                    season = episode.season,
                    episode = episode.number,
                    episodeTitle = episode.title,
                    startPositionMs = 0L,
                    skipSegments = emptyList()
                )
                _activePlayback.value = updated
                loadSkipSegmentsForSession(updated)
            }
        }
    }

    private fun loadSkipSegmentsForSession(session: PlaybackSession) {
        if (session.type != MediaType.SERIES || session.season == null || session.episode == null) return
        viewModelScope.launch(CrashGuard.handler) {
            val segments = mediaRepo.loadSkipSegments(
                imdbId = session.imdbId ?: session.mediaId.takeIf { it.startsWith("tt") },
                tmdbId = session.tmdbId,
                season = session.season,
                episode = session.episode,
                durationMs = 0L
            )
            if (segments.isNotEmpty() && _activePlayback.value?.streamUrl == session.streamUrl) {
                _activePlayback.update { it?.copy(skipSegments = segments) }
            }
        }
    }

    fun searchOpenSubtitlesForPlayer() {
        val current = _activePlayback.value ?: return
        viewModelScope.launch(CrashGuard.handler) {
            _isSearchingOpenSubs.value = true
            val item = MediaItem(
                id = current.mediaId,
                title = current.title,
                type = current.type,
                imdbId = current.imdbId,
                tmdbId = current.tmdbId
            )
            val s = prefsRepo.settingsFlow.first()
            _openSubResults.value = mediaRepo.searchOpenSubtitles(item, current.season, current.episode, s)
            _isSearchingOpenSubs.value = false
        }
    }

    fun applyOpenSubtitle(sub: OsSubtitle, onReady: (SubtitleTrack) -> Unit = {}) {
        viewModelScope.launch(CrashGuard.handler) {
            mediaRepo.downloadOpenSubtitle(sub)
                .onSuccess { track ->
                    _activePlayback.update { session ->
                        session?.copy(subtitles = (listOf(track) + session.subtitles).distinctBy { it.url })
                    }
                    onReady(track)
                }
                .onFailure { err ->
                    showSettingsBanner("Subtitle error: ${err.message}")
                }
        }
    }

    fun resolveTrailer(urlOrId: String) {
        viewModelScope.launch(CrashGuard.handler) {
            _isResolvingTrailer.value = true
            _resolvedTrailer.value = mediaRepo.resolveYoutubeTrailer(urlOrId)
            _isResolvingTrailer.value = false
        }
    }

    fun clearResolvedTrailer() {
        _resolvedTrailer.value = null
        _isResolvingTrailer.value = false
    }

    fun resumeWatchProgress(progress: WatchProgress) {
        val url = progress.streamUrl ?: return
        val subtitleLabel = if (progress.season != null && progress.episode != null) {
            "S${progress.season}:E${progress.episode} ${progress.episodeTitle.orEmpty()}".trim()
        } else {
            "Resume"
        }
        _isPlayerMinimized.value = false
        val session = PlaybackSession(
            mediaId = progress.mediaId,
            type = progress.type,
            title = progress.title,
            titleLogoUrl = _heroLogoUrls.value[progress.mediaId]
                ?: progress.mediaId.takeIf { it.startsWith("tt") }?.let { "https://images.metahub.space/logo/medium/$it/img" },
            subtitleLabel = subtitleLabel,
            posterUrl = progress.posterUrl,
            backdropUrl = progress.backdropUrl,
            streamUrl = url,
            isTorrent = url.startsWith("magnet:", true),
            season = progress.season,
            episode = progress.episode,
            episodeTitle = progress.episodeTitle,
            startPositionMs = progress.positionMs
        )
        _activePlayback.value = session
        loadSkipSegmentsForSession(session)
    }

    fun savePlaybackProgress(positionMs: Long, durationMs: Long) {
        val session = _activePlayback.value ?: return
        if (positionMs > 0L) {
            _activePlayback.update { cur -> cur?.copy(startPositionMs = positionMs) }
        }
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
        _isPlayerMinimized.value = false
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

    fun openLanguageFeed(lang: DiscoveryFeeds.LangFeed, onReady: () -> Unit) {
        viewModelScope.launch(CrashGuard.handler) {
            val s = prefsRepo.settingsFlow.first()
            _selectedCatalogRow.value = mediaRepo.loadLanguageDiscoveryRow(lang, s)
            onReady()
        }
    }

    fun openGenreFeed(genre: DiscoveryFeeds.GenreFeed, onReady: () -> Unit) {
        viewModelScope.launch(CrashGuard.handler) {
            val s = prefsRepo.settingsFlow.first()
            _selectedCatalogRow.value = mediaRepo.loadGenreDiscoveryRow(genre, s)
            onReady()
        }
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
            showSettingsBanner("Download started: $label")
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
            showSettingsBanner("Watch history cleared for ${activeProfile.value.name}")
        }
    }

    @OptIn(ExperimentalCoilApi::class)
    fun clearImageCache(context: Context) {
        context.imageLoader.memoryCache?.clear()
        context.imageLoader.diskCache?.clear()
        CrashGuard.log("Cache", "Cleared image memory & disk cache")
        showSettingsBanner("Image cache cleared")
    }

    fun clearContinueWatchingCache() {
        viewModelScope.launch {
            val profileId = prefsRepo.activeProfileIdFlow.first()
            prefsRepo.clearWatchHistory(profileId)
            CrashGuard.log("Cache", "Cleared Continue Watching cache for $profileId")
            showSettingsBanner("Cache cleared")
        }
    }

    @OptIn(ExperimentalCoilApi::class)
    fun clearMetadataCache(context: Context) {
        viewModelScope.launch {
            context.imageLoader.memoryCache?.clear()
            context.imageLoader.diskCache?.clear()
            refreshHome()
            CrashGuard.log("Cache", "Cleared metadata cache and refreshed home catalogs")
            showSettingsBanner("Cache cleared. Refreshing in the background")
        }
    }

    fun sendTestNotification(context: Context) {
        val currentSettings = settings.value
        if (!currentSettings.episodeReleaseAlertsEnabled) {
            showSettingsBanner("Notifications are currently disabled")
            return
        }
        val firstWatchlistTitle = activeLibrary.value.watchlist.firstOrNull()?.title
            ?: heroItems.value.firstOrNull()?.title
            ?: "Saved Show"
        runCatching {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
            val channelId = "zuuvio_releases"
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                val ch = android.app.NotificationChannel(
                    channelId,
                    "Episode Release Alerts",
                    android.app.NotificationManager.IMPORTANCE_DEFAULT
                )
                nm.createNotificationChannel(ch)
            }
            val notif = android.app.Notification.Builder(context, channelId)
                .setSmallIcon(com.zuuvio.app.R.drawable.ic_zuuvio_logo)
                .setContentTitle("New Episode Available")
                .setContentText("New episode of $firstWatchlistTitle is ready to watch")
                .setAutoCancel(true)
                .build()
            nm.notify(1042, notif)
            CrashGuard.log("Notifications", "Sent test notification for $firstWatchlistTitle")
            showSettingsBanner("Test notification sent for $firstWatchlistTitle")
        }.onFailure { err ->
            CrashGuard.log("Notifications", "Notification failed: ${err.message}")
            showSettingsBanner("Enable system notification permission to receive alerts")
        }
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
                    showSettingsBanner("Backup restored (${it.addons.size} addons, ${it.profiles.size} profiles)")
                    refreshHome()
                }
                .onFailure { err ->
                    showSettingsBanner("Backup import failed: ${err.message ?: "Invalid JSON"}")
                }
        }
    }

    fun clearSettingsMessage() {
        settingsBannerJob?.cancel()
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

    fun verifyProfilePin(profile: UserProfile, pin: String): Boolean {
        if (!profile.isPinLocked) return true
        if (PinGuard.remainingMs() > 0L) return false
        val ok = ProfileLock.verify(pin, profile.pinHash, profile.pinSalt)
        if (ok) PinGuard.ok() else PinGuard.miss()
        return ok
    }

    fun updateProfilePin(profileId: String, newPin: String) {
        viewModelScope.launch {
            if (newPin.isBlank()) {
                prefsRepo.updateProfilePin(profileId, "", "")
                showSettingsBanner("Profile PIN removed")
            } else {
                val (hash, salt) = ProfileLock.hash(newPin)
                prefsRepo.updateProfilePin(profileId, hash, salt)
                showSettingsBanner("Profile PIN updated")
            }
        }
    }

    fun refreshInstalledPluginSets() {
        _installedCsIds.value = mediaRepo.csHost.installed().map { "${it.internalName}@${it.repoTag}" }.toSet()
        _installedNuvioIds.value = mediaRepo.nuvioHost.installed().map { "${it.id}@${it.repoTag}" }.toSet()
    }

    fun installCsRepo(input: String) {
        viewModelScope.launch(CrashGuard.handler) {
            _addonMessage.value = "Checking CloudStream repository..."
            mediaRepo.resolveCsRepo(input)
                .onSuccess { repo ->
                    prefsRepo.upsertCsRepo(repo)
                    val plugins = mediaRepo.listCsPlugins(repo)
                    _csPluginsByRepo.update { it + (repo.url to plugins) }
                    _addonMessage.value = "Added CloudStream repo: ${repo.name} (${plugins.size} plugins)"
                }
                .onFailure { err ->
                    _addonMessage.value = "CloudStream repo error: ${err.message}"
                }
        }
    }

    fun loadCsRepoPlugins(repo: InstalledCsRepo) {
        viewModelScope.launch(CrashGuard.handler) {
            val plugins = mediaRepo.listCsPlugins(repo)
            _csPluginsByRepo.update { it + (repo.url to plugins) }
        }
    }

    fun removeCsRepo(repoUrl: String) {
        viewModelScope.launch {
            mediaRepo.csHost.uninstallRepo(repoUrl)
            prefsRepo.removeCsRepo(repoUrl)
            _csPluginsByRepo.update { it - repoUrl }
            refreshInstalledPluginSets()
            _addonMessage.value = "Removed CloudStream repository"
        }
    }

    fun installCsPlugin(plugin: CsPluginInfo, repoUrl: String) {
        viewModelScope.launch(CrashGuard.handler) {
            _addonMessage.value = "Installing ${plugin.name}..."
            mediaRepo.installCsPlugin(plugin, repoUrl)
                .onSuccess { count ->
                    refreshInstalledPluginSets()
                    refreshHome()
                    _addonMessage.value = "Installed ${plugin.name} ($count sources registered)"
                }
                .onFailure { err ->
                    _addonMessage.value = "Failed ${plugin.name}: ${err.message}"
                }
        }
    }

    fun uninstallCsPlugin(plugin: CsPluginInfo, repoUrl: String) {
        mediaRepo.uninstallCsPlugin(plugin, repoUrl)
        refreshInstalledPluginSets()
        refreshHome()
        _addonMessage.value = "Uninstalled ${plugin.name}"
    }

    fun toggleCsPluginEnabled(plugin: CsPluginInfo, repoUrl: String) {
        viewModelScope.launch {
            val s = prefsRepo.settingsFlow.first()
            val key = mediaRepo.csPluginKey(plugin, repoUrl)
            val next = if (key in s.disabledCsPluginIds) {
                s.disabledCsPluginIds - key
            } else {
                s.disabledCsPluginIds + key
            }
            prefsRepo.updateSettings(s.copy(disabledCsPluginIds = next))
            refreshHome()
            val nowEnabled = key !in next
            _addonMessage.value = "${plugin.name} ${if (nowEnabled) "enabled" else "disabled"}"
        }
    }

    fun hasCsPluginSettings(plugin: CsPluginInfo, repoUrl: String): Boolean =
        mediaRepo.hasCsPluginSettings(plugin, repoUrl)

    fun openCsPluginSettings(plugin: CsPluginInfo, repoUrl: String, context: Context) {
        val uiCtx = CrashGuard.activity?.get() ?: context
        if (!mediaRepo.openCsPluginSettings(plugin, repoUrl, uiCtx)) {
            _addonMessage.value = "${plugin.name} has no native settings"
        }
    }

    fun togglePinnedStreamAddon(addonName: String) {
        viewModelScope.launch {
            val s = prefsRepo.settingsFlow.first()
            val next = if (addonName in s.pinnedStreamAddons) {
                s.pinnedStreamAddons - addonName
            } else {
                s.pinnedStreamAddons + addonName
            }
            prefsRepo.updateSettings(s.copy(pinnedStreamAddons = next))
            showSettingsBanner(if (addonName in next) "Pinned $addonName" else "Unpinned $addonName")
        }
    }

    fun installNuvioRepo(input: String) {
        viewModelScope.launch(CrashGuard.handler) {
            _addonMessage.value = "Checking Nuvio JS repository..."
            mediaRepo.resolveNuvioRepo(input)
                .onSuccess { repo ->
                    prefsRepo.upsertNuvioRepo(repo)
                    val scrapers = mediaRepo.listNuvioScrapers(repo)
                    _nuvioScrapersByRepo.update { it + (repo.url to scrapers) }
                    _addonMessage.value = "Added Nuvio JS repo: ${repo.name} (${scrapers.size} scrapers)"
                }
                .onFailure { err ->
                    _addonMessage.value = "Nuvio repo error: ${err.message}"
                }
        }
    }

    fun loadNuvioRepoScrapers(repo: InstalledNuvioRepo) {
        viewModelScope.launch(CrashGuard.handler) {
            val scrapers = mediaRepo.listNuvioScrapers(repo)
            _nuvioScrapersByRepo.update { it + (repo.url to scrapers) }
        }
    }

    fun removeNuvioRepo(repoUrl: String) {
        viewModelScope.launch {
            mediaRepo.nuvioHost.uninstallRepo(repoUrl)
            prefsRepo.removeNuvioRepo(repoUrl)
            _nuvioScrapersByRepo.update { it - repoUrl }
            refreshInstalledPluginSets()
            _addonMessage.value = "Removed Nuvio JS repository"
        }
    }

    fun installNuvioScraper(scraper: NuvioScraperInfo, repoUrl: String) {
        viewModelScope.launch(CrashGuard.handler) {
            _addonMessage.value = "Installing ${scraper.name}..."
            mediaRepo.installNuvioScraper(scraper, repoUrl)
                .onSuccess {
                    refreshInstalledPluginSets()
                    _addonMessage.value = "Installed Nuvio JS scraper: ${scraper.name}"
                }
                .onFailure { err ->
                    _addonMessage.value = "Failed ${scraper.name}: ${err.message}"
                }
        }
    }

    fun uninstallNuvioScraper(scraper: NuvioScraperInfo, repoUrl: String) {
        mediaRepo.uninstallNuvioScraper(scraper, repoUrl)
        refreshInstalledPluginSets()
        _addonMessage.value = "Uninstalled ${scraper.name}"
    }

    fun clearCloudflareCookies() {
        runCatching { CookieManager.getInstance().removeAllCookies(null) }
        _addonMessage.value = "Cleared Cloudflare cookies"
    }

    fun resetSourceHealth() {
        SourceHealth.reset()
        showSettingsBanner("Source health statistics reset")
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
            ZuuvioLayout.setMode(updated.layoutMode)
            ZuuvioHaptics.enabled = updated.enableHaptics
            val needsReload = prev.tmdbApiKey != updated.tmdbApiKey ||
                prev.kidsSafeFilter != updated.kidsSafeFilter ||
                prev.showDemoFallback != updated.showDemoFallback ||
                prev.showArchiveFreeFilms != updated.showArchiveFreeFilms ||
                prev.includeAdultContent != updated.includeAdultContent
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
            showSettingsBanner("Catalog order & visibility reset")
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
            showSettingsBanner("All settings reset to defaults")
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
