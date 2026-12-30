package com.zuuvio.app

import android.app.Activity
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import coil.compose.AsyncImage
import com.zuuvio.app.data.reikai.CrashGuard
import com.zuuvio.app.data.reikai.ZuuvioHaptics
import com.zuuvio.app.data.reikai.ZuuvioLayout
import java.lang.ref.WeakReference
import com.zuuvio.app.model.MediaItem
import com.zuuvio.app.model.MediaType
import com.zuuvio.app.model.WatchProgress
import com.zuuvio.app.ui.components.FloatingNavItem
import com.zuuvio.app.ui.components.FloatingNavigationBar
import com.zuuvio.app.ui.screens.AddonsScreen
import com.zuuvio.app.ui.screens.CatalogBrowseScreen
import com.zuuvio.app.ui.screens.DetailScreen
import com.zuuvio.app.ui.screens.HomeScreen
import com.zuuvio.app.ui.screens.LibraryScreen
import com.zuuvio.app.ui.screens.PersonDetailScreen
import com.zuuvio.app.ui.screens.PlayerScreen
import com.zuuvio.app.ui.screens.ProfileHubScreen
import com.zuuvio.app.ui.screens.ProfilePickerScreen
import com.zuuvio.app.ui.screens.SearchScreen
import com.zuuvio.app.ui.screens.SettingsScreen
import com.zuuvio.app.ui.screens.SourceInstallSection
import com.zuuvio.app.ui.screens.StreamsScreen
import com.zuuvio.app.ui.theme.LocalHaze
import com.zuuvio.app.ui.theme.NuvioBg
import com.zuuvio.app.ui.theme.NuvioSurface
import com.zuuvio.app.ui.theme.NuvioSurfaceElevated
import com.zuuvio.app.ui.theme.NuvioTextPrimary
import com.zuuvio.app.ui.theme.NuvioTextSecondary
import com.zuuvio.app.ui.theme.NuvioTheme
import com.zuuvio.app.ui.viewmodel.MainViewModel
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

private sealed class AppRoute(val route: String, val label: String, val icon: ImageVector? = null) {
    data object Home : AppRoute("home", "Home", Icons.Default.Home)
    data object Search : AppRoute("search", "Search", Icons.Default.Search)
    data object Library : AppRoute("library", "Library", Icons.Default.Bookmarks)
    data object ProfileHub : AppRoute("profile_hub", "Profile", Icons.Default.Settings)
    data object Settings : AppRoute("settings", "Settings", Icons.Default.Settings)
    data object Addons : AppRoute("addons", "Addons")
    data object CloudStream : AppRoute("cloudstream", "CloudStream")
    data object Plugins : AppRoute("plugins", "Plugins")
    data object Detail : AppRoute("detail", "Detail")
    data object Streams : AppRoute("streams", "Streams")
    data object Catalog : AppRoute("catalog", "Catalog")
    data object Person : AppRoute("person", "Person")
    data object Player : AppRoute("player", "Player")
    data object Profiles : AppRoute("profiles", "Profiles")
}

class MainActivity : AppCompatActivity() {
    companion object {
        @Volatile
        var current: WeakReference<Activity>? = null
    }

    override fun onResume() {
        super.onResume()
        current = WeakReference(this)
        CrashGuard.activity = WeakReference(this)
        com.lagradost.cloudstream3.CommonActivity.setActivityInstance(this)
    }

    override fun onPause() {
        if (current?.get() === this) current = null
        if (com.lagradost.cloudstream3.CommonActivity.activity === this) {
            com.lagradost.cloudstream3.CommonActivity.setActivityInstance(null)
        }
        super.onPause()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        ZuuvioLayout.init(this, intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        current = WeakReference(this)
        com.lagradost.cloudstream3.CommonActivity.setActivityInstance(this)
        CrashGuard.install(applicationContext)
        CrashGuard.activity = WeakReference(this)
        ZuuvioLayout.init(this, intent)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )

        val app = application as ZuuvioApplication
        setContent {
            val vm: MainViewModel = viewModel(
                factory = MainViewModel.Factory(
                    app.preferencesRepository,
                    app.mediaRepository,
                    app.trackingSyncClient
                )
            )
            val settings by vm.settings.collectAsState()
            LaunchedEffect(settings.layoutMode, settings.enableHaptics) {
                ZuuvioLayout.setMode(settings.layoutMode)
                ZuuvioHaptics.enabled = settings.enableHaptics
            }
            NuvioTheme(
                accentColor = Color(settings.resolvedAccentColorHex()),
                appFont = settings.appFont,
                amoledBlack = settings.amoledBlack
            ) {
                NuvioAppRoot(vm)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NuvioAppRoot(vm: MainViewModel) {
    val context = LocalContext.current
    val view = LocalView.current
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val profiles by vm.profiles.collectAsState()
    val activeProfile by vm.activeProfile.collectAsState()
    val addons by vm.addons.collectAsState()
    val settings by vm.settings.collectAsState()
    val library by vm.activeLibrary.collectAsState()
    val heroItems by vm.heroItems.collectAsState()
    val homeRows by vm.homeRows.collectAsState()
    val catalogConfigs by vm.managedCatalogConfigs.collectAsState()
    val isHomeLoading by vm.isHomeLoading.collectAsState()
    val searchResults by vm.searchResults.collectAsState()
    val isSearching by vm.isSearching.collectAsState()
    val detailState by vm.detailState.collectAsState()
    val activePlayback by vm.activePlayback.collectAsState()
    val addonMessage by vm.addonMessage.collectAsState()
    val settingsMessage by vm.settingsMessage.collectAsState()
    val exportedBackupJson by vm.exportedBackupJson.collectAsState()
    val selectedCatalogRow by vm.selectedCatalogRow.collectAsState()
    val personDetail by vm.personDetail.collectAsState()
    val isPersonLoading by vm.isPersonLoading.collectAsState()
    val traktDeviceCode by vm.traktDeviceCode.collectAsState()
    val traktAuthStatus by vm.traktAuthStatus.collectAsState()
    val isPlayerMinimized by vm.isPlayerMinimized.collectAsState()
    val csRepos by vm.csRepos.collectAsState()
    val csPluginsByRepo by vm.csPluginsByRepo.collectAsState()
    val installedCsIds by vm.installedCsIds.collectAsState()
    val csLoadedVersion by vm.csLoadedVersion.collectAsState()
    val nuvioRepos by vm.nuvioRepos.collectAsState()
    val nuvioScrapersByRepo by vm.nuvioScrapersByRepo.collectAsState()
    val installedNuvioIds by vm.installedNuvioIds.collectAsState()
    val openSubResults by vm.openSubResults.collectAsState()
    val isSearchingOpenSubs by vm.isSearchingOpenSubs.collectAsState()
    val resolvedTrailer by vm.resolvedTrailer.collectAsState()
    val isResolvingTrailer by vm.isResolvingTrailer.collectAsState()
    val lastUsedStreamUrl by vm.lastUsedStreamUrl.collectAsState()
    val lastUsedStreamAddon by vm.lastUsedStreamAddon.collectAsState()

    var actionSheetItem by remember { mutableStateOf<MediaItem?>(null) }
    var actionSheetProgress by remember { mutableStateOf<WatchProgress?>(null) }
    var navBarCollapsed by remember { mutableStateOf(false) }

    LaunchedEffect(currentRoute) {
        navBarCollapsed = false
    }

    LaunchedEffect(settings.statusBarVisible, currentRoute) {
        if (currentRoute != AppRoute.Player.route) {
            val activity = context as? Activity
            if (activity != null) {
                val controller = WindowCompat.getInsetsController(activity.window, view)
                controller.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                if (settings.statusBarVisible) {
                    controller.show(WindowInsetsCompat.Type.statusBars())
                } else {
                    controller.hide(WindowInsetsCompat.Type.statusBars())
                }
            }
        }
    }

    val barCollapseConnection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y < -10f) navBarCollapsed = true
                else if (available.y > 10f) navBarCollapsed = false
                return Offset.Zero
            }
        }
    }

    val hazeState = rememberHazeState()
    val totalSourcesCount = addons.size + installedCsIds.size + installedNuvioIds.size

    val floatingTabs = remember {
        listOf(
            FloatingNavItem(AppRoute.Home.route, AppRoute.Home.label, Icons.Default.Home),
            FloatingNavItem(AppRoute.Search.route, AppRoute.Search.label, Icons.Default.Search),
            FloatingNavItem(AppRoute.Library.route, AppRoute.Library.label, Icons.Default.Bookmarks),
            FloatingNavItem(AppRoute.ProfileHub.route, AppRoute.ProfileHub.label, Icons.Default.Settings, isProfileTab = true)
        )
    }
    val showFloatingBar = currentRoute in floatingTabs.map { it.route }

    CompositionLocalProvider(LocalHaze provides if (settings.enableBlurEffects) hazeState else null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .nestedScroll(barCollapseConnection)
        ) {
            NavHost(
                navController = navController,
                startDestination = AppRoute.Home.route,
                enterTransition = { fadeIn(tween(140)) },
                exitTransition = { fadeOut(tween(110)) },
                popEnterTransition = { fadeIn(tween(140)) },
                popExitTransition = { fadeOut(tween(110)) },
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (settings.enableBlurEffects) Modifier.hazeSource(state = hazeState) else Modifier)
            ) {
            composable(AppRoute.Home.route) {
                HomeScreen(
                    settings = settings,
                    heroItems = heroItems,
                    rows = homeRows,
                    library = library,
                    isLoading = isHomeLoading,
                    onItemClick = { item ->
                        vm.openDetail(item)
                        navController.navigate(AppRoute.Detail.route)
                    },
                    onItemLongClick = { item ->
                        actionSheetProgress = null
                        actionSheetItem = item
                    },
                    onOpenCatalogRow = { row ->
                        vm.openCatalogRow(row)
                        navController.navigate(AppRoute.Catalog.route)
                    },
                    onResumeProgress = { progress ->
                        vm.resumeWatchProgress(progress)
                        navController.navigate(AppRoute.Player.route)
                    },
                    onProgressLongClick = { progress ->
                        actionSheetProgress = progress
                        actionSheetItem = MediaItem(
                            id = progress.mediaId,
                            title = progress.title,
                            type = progress.type,
                            posterUrl = progress.posterUrl,
                            backdropUrl = progress.backdropUrl
                        )
                    },
                    onRefreshHome = vm::refreshHome,
                    onHeroPlay = { item ->
                        vm.openDetail(item)
                        navController.navigate(AppRoute.Detail.route)
                    },
                    onHeroWatchlist = vm::toggleWatchlist,
                    onOpenSearch = {
                        navController.navigate(AppRoute.Search.route) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onOpenDownloads = { navController.navigate(AppRoute.Addons.route) },
                    onOpenLanguageFeed = { lang ->
                        vm.openLanguageFeed(lang) {
                            navController.navigate(AppRoute.Catalog.route)
                        }
                    },
                    onOpenGenreFeed = { genre ->
                        vm.openGenreFeed(genre) {
                            navController.navigate(AppRoute.Catalog.route)
                        }
                    }
                )
            }

            composable(AppRoute.Search.route) {
                SearchScreen(
                    results = searchResults,
                    watchedIds = library.watchedIds,
                    isSearching = isSearching,
                    onSearch = { q, immediate -> vm.search(q, immediate) },
                    onItemClick = { item ->
                        vm.openDetail(item)
                        navController.navigate(AppRoute.Detail.route)
                    },
                    onItemLongClick = { item ->
                        actionSheetProgress = null
                        actionSheetItem = item
                    },
                    onOpenLanguageFeed = { lang ->
                        vm.openLanguageFeed(lang) {
                            navController.navigate(AppRoute.Catalog.route)
                        }
                    },
                    onOpenGenreFeed = { genre ->
                        vm.openGenreFeed(genre) {
                            navController.navigate(AppRoute.Catalog.route)
                        }
                    }
                )
            }

            composable(AppRoute.Library.route) {
                LibraryScreen(
                    activeProfile = activeProfile,
                    library = library,
                    onItemClick = { item ->
                        vm.openDetail(item)
                        navController.navigate(AppRoute.Detail.route)
                    },
                    onItemLongClick = { item ->
                        actionSheetProgress = null
                        actionSheetItem = item
                    },
                    onResumeProgress = { progress ->
                        vm.resumeWatchProgress(progress)
                        navController.navigate(AppRoute.Player.route)
                    },
                    onRemoveProgress = vm::removeProgress,
                    onCreateCollection = vm::createCollection,
                    onDeleteCollection = vm::deleteCollection,
                    onPlayDownload = { entry, uri ->
                        vm.playDownloadedEntry(entry, uri)
                        navController.navigate(AppRoute.Player.route)
                    },
                    onRemoveDownload = { id -> vm.removeDownload(context, id) }
                )
            }

            composable(AppRoute.ProfileHub.route) {
                ProfileHubScreen(
                    activeProfile = activeProfile,
                    allProfiles = profiles,
                    watchlist = library.watchlist,
                    continueWatching = library.continueWatching,
                    watchedIds = library.watchedIds,
                    totalSourcesCount = totalSourcesCount,
                    onSwitchProfile = { profile -> vm.selectProfile(profile.id) },
                    onOpenProfilesManager = { navController.navigate(AppRoute.Profiles.route) },
                    onOpenSettings = { navController.navigate(AppRoute.Settings.route) },
                    onOpenAddons = { navController.navigate(AppRoute.Addons.route) },
                    onOpenCloudStream = { navController.navigate(AppRoute.CloudStream.route) },
                    onOpenPlugins = { navController.navigate(AppRoute.Plugins.route) },
                    onOpenLibrary = {
                        navController.navigate(AppRoute.Library.route) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onItemClick = { item ->
                        vm.openDetail(item)
                        navController.navigate(AppRoute.Detail.route)
                    },
                    onResumeProgress = { progress ->
                        vm.resumeWatchProgress(progress)
                        navController.navigate(AppRoute.Player.route)
                    },
                    onRemoveProgress = { progress -> vm.removeProgress(progress.mediaId) }
                )
            }

            composable(AppRoute.Settings.route) {
                SettingsScreen(
                    activeProfile = activeProfile,
                    addonsCount = totalSourcesCount,
                    settings = settings,
                    statusMessage = settingsMessage,
                    exportedBackupJson = exportedBackupJson,
                    traktDeviceCode = traktDeviceCode,
                    traktAuthStatus = traktAuthStatus,
                    onSaveSettings = vm::saveSettings,
                    onResetSettings = vm::resetAllSettings,
                    onStartTraktPairing = vm::startTraktDeviceAuth,
                    onVerifyTraktPairing = vm::pollTraktDeviceToken,
                    onDisconnectTrakt = vm::disconnectTrakt,
                    onOpenProfiles = { navController.navigate(AppRoute.Profiles.route) },
                    onOpenAddons = { navController.navigate(AppRoute.Addons.route) },
                    onOpenCloudStream = { navController.navigate(AppRoute.CloudStream.route) },
                    onOpenPlugins = { navController.navigate(AppRoute.Plugins.route) },
                    onClearHistory = vm::clearWatchHistory,
                    onClearImageCache = vm::clearImageCache,
                    onExportBackup = vm::exportBackup,
                    onDismissExportedBackup = vm::clearExportedBackup,
                    onImportBackup = vm::importBackup,
                    catalogConfigs = catalogConfigs,
                    onRefreshCatalogs = vm::refreshHome,
                    onToggleCatalogEnabled = vm::toggleCatalogEnabled,
                    onToggleCatalogHeroSource = vm::toggleCatalogHeroSource,
                    onSetCatalogPlacement = vm::setCatalogPlacement,
                    onRenameCatalog = vm::renameCatalog,
                    onMoveCatalog = vm::moveCatalog,
                    onResetCatalogs = vm::resetCatalogConfigs,
                    onResetSourceHealth = vm::resetSourceHealth,
                    onClearContinueWatchingCache = vm::clearContinueWatchingCache,
                    onClearMetadataCache = vm::clearMetadataCache,
                    onSendTestNotification = vm::sendTestNotification,
                    onOpenLibrary = {
                        navController.navigate(AppRoute.Library.route) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onBack = { navController.popBackStack() },
                    onDismissStatusMessage = vm::clearSettingsMessage
                )
            }

            listOf(
                AppRoute.Addons to SourceInstallSection.ADDONS,
                AppRoute.CloudStream to SourceInstallSection.CLOUDSTREAM,
                AppRoute.Plugins to SourceInstallSection.JS_PLUGINS
            ).forEach { (routeObj, section) ->
                composable(routeObj.route) {
                    AddonsScreen(
                        section = section,
                        addons = addons,
                        statusMessage = addonMessage,
                        onBack = { navController.popBackStack() },
                        onInstallAddon = vm::installAddon,
                        onToggleAddon = vm::toggleAddon,
                        onRemoveAddon = vm::removeAddon,
                        csRepos = csRepos,
                        csPluginsByRepo = csPluginsByRepo,
                        installedCsIds = installedCsIds,
                        disabledCsPluginIds = settings.disabledCsPluginIds,
                        csLoadedVersion = csLoadedVersion,
                        nuvioRepos = nuvioRepos,
                        nuvioScrapersByRepo = nuvioScrapersByRepo,
                        installedNuvioIds = installedNuvioIds,
                        onInstallCsRepo = vm::installCsRepo,
                        onLoadCsRepoPlugins = vm::loadCsRepoPlugins,
                        onRemoveCsRepo = vm::removeCsRepo,
                        onInstallCsPlugin = vm::installCsPlugin,
                        onUninstallCsPlugin = vm::uninstallCsPlugin,
                        onToggleCsPluginEnabled = vm::toggleCsPluginEnabled,
                        hasCsPluginSettings = vm::hasCsPluginSettings,
                        onOpenCsPluginSettings = vm::openCsPluginSettings,
                        onInstallNuvioRepo = vm::installNuvioRepo,
                        onLoadNuvioRepoScrapers = vm::loadNuvioRepoScrapers,
                        onRemoveNuvioRepo = vm::removeNuvioRepo,
                        onInstallNuvioScraper = vm::installNuvioScraper,
                        onUninstallNuvioScraper = vm::uninstallNuvioScraper,
                        onClearCloudflareCookies = vm::clearCloudflareCookies
                    )
                }
            }

            composable(AppRoute.Catalog.route) {
                val row = selectedCatalogRow
                if (row != null) {
                    CatalogBrowseScreen(
                        row = row,
                        watchedIds = library.watchedIds,
                        onBack = { navController.popBackStack() },
                        onItemClick = { item ->
                            vm.openDetail(item)
                            navController.navigate(AppRoute.Detail.route)
                        },
                        onItemLongClick = { item ->
                            actionSheetProgress = null
                            actionSheetItem = item
                        }
                    )
                }
            }

            composable(AppRoute.Person.route) {
                PersonDetailScreen(
                    person = personDetail,
                    isLoading = isPersonLoading,
                    watchedIds = library.watchedIds,
                    onBack = { navController.popBackStack() },
                    onItemClick = { item ->
                        vm.openDetail(item)
                        navController.navigate(AppRoute.Detail.route)
                    }
                )
            }

            composable(AppRoute.Detail.route) {
                val detailItemId = detailState.detail?.item?.id
                val isInWatchlist = detailItemId != null && library.watchlist.any { it.id == detailItemId }
                val isWatched = detailItemId != null && detailItemId in library.watchedIds
                DetailScreen(
                    state = detailState,
                    isInWatchlist = isInWatchlist,
                    isWatched = isWatched,
                    collections = library.collections,
                    useExternalPlayer = settings.useExternalPlayer,
                    showCastRow = settings.showCastRow,
                    defaultCompactEpisodes = settings.episodeCardsCompact,
                    onBack = { navController.popBackStack() },
                    onToggleWatchlist = vm::toggleWatchlist,
                    onToggleWatched = { id -> vm.toggleWatched(id) },
                    onToggleInCollection = vm::toggleItemInCollection,
                    onCreateCollection = vm::createCollection,
                    onCastClick = { member ->
                        vm.openPerson(member.tmdbPersonId, member.name, member.profileUrl)
                        navController.navigate(AppRoute.Person.route)
                    },
                    onSelectSeason = vm::selectSeason,
                    onFetchMovieStreams = {
                        vm.fetchStreamsForMovie(
                            onAutoPlayReady = if (settings.autoResolveBestStream) {
                                { navController.navigate(AppRoute.Player.route) }
                            } else null
                        )
                        navController.navigate(AppRoute.Streams.route)
                    },
                    onFetchEpisodeStreams = { s, e, title ->
                        vm.fetchStreamsForEpisode(
                            season = s,
                            episodeNumber = e,
                            episodeTitle = title,
                            onAutoPlayReady = if (settings.autoResolveBestStream) {
                                { navController.navigate(AppRoute.Player.route) }
                            } else null
                        )
                        navController.navigate(AppRoute.Streams.route)
                    },
                    onPlayStream = { stream ->
                        vm.startPlayback(stream)
                        navController.navigate(AppRoute.Player.route)
                    },
                    onDownloadStream = { stream, item, s, e, epTitle ->
                        vm.enqueueDownload(context, stream, item, s, e, epTitle)
                    },
                    onFetchMovieStreamsWithLang = { lang ->
                        vm.fetchStreamsForMovie(lang = lang)
                        navController.navigate(AppRoute.Streams.route)
                    },
                    onFetchEpisodeStreamsWithLang = { s, e, title, lang ->
                        vm.fetchStreamsForEpisode(season = s, episodeNumber = e, episodeTitle = title, lang = lang)
                        navController.navigate(AppRoute.Streams.route)
                    },
                    resolvedTrailer = resolvedTrailer,
                    isResolvingTrailer = isResolvingTrailer,
                    onResolveTrailer = vm::resolveTrailer,
                    onClearTrailer = vm::clearResolvedTrailer
                )
            }

            composable(AppRoute.Streams.route) {
                StreamsScreen(
                    state = detailState,
                    continueWatching = library.continueWatching,
                    lastUsedStreamUrl = lastUsedStreamUrl,
                    lastUsedStreamAddon = lastUsedStreamAddon,
                    useExternalPlayer = settings.useExternalPlayer,
                    pinnedAddons = settings.pinnedStreamAddons,
                    onTogglePinAddon = vm::togglePinnedStreamAddon,
                    onBack = { navController.popBackStack() },
                    onRefresh = vm::refreshCurrentStreams,
                    onPlayStream = { stream, positionMs ->
                        vm.startPlayback(stream, startPositionMs = positionMs)
                        navController.navigate(AppRoute.Player.route)
                    },
                    onDownloadStream = { stream, item, s, e, epTitle ->
                        vm.enqueueDownload(context, stream, item, s, e, epTitle)
                    }
                )
            }

            composable(AppRoute.Player.route) {
                val session = activePlayback
                if (session != null) {
                    PlayerScreen(
                        session = session,
                        settings = settings,
                        onSaveProgress = vm::savePlaybackProgress,
                        onSwitchStream = vm::switchStreamInPlayer,
                        onSelectEpisode = vm::playEpisodeFromPlayer,
                        onBack = {
                            vm.clearPlayback()
                            navController.popBackStack()
                        },
                        onMinimize = {
                            vm.minimizePlayer()
                            navController.popBackStack()
                        },
                        onFailoverStream = vm::failoverNextStream,
                        onStreamHealthy = vm::markStreamHealthy,
                        openSubResults = openSubResults,
                        isSearchingOpenSubs = isSearchingOpenSubs,
                        onSearchOpenSubs = vm::searchOpenSubtitlesForPlayer,
                        onApplyOpenSub = vm::applyOpenSubtitle
                    )
                }
            }

            composable(AppRoute.Profiles.route) {
                ProfilePickerScreen(
                    profiles = profiles,
                    activeProfileId = activeProfile.id,
                    onSelectProfile = { profile ->
                        vm.selectProfile(profile.id)
                        navController.popBackStack()
                    },
                    onAddProfile = vm::addProfile,
                    onDeleteProfile = vm::deleteProfile,
                    onVerifyProfilePin = vm::verifyProfilePin,
                    onUpdateProfilePin = vm::updateProfilePin
                )
            }
        }

        val minimizedSession = activePlayback
        AnimatedVisibility(
            visible = isPlayerMinimized && minimizedSession != null && showFloatingBar,
            enter = fadeIn(tween(180)) + slideInVertically(tween(220)) { it / 2 },
            exit = fadeOut(tween(150)) + slideOutVertically(tween(180)) { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = if (navBarCollapsed) 84.dp else 94.dp)
        ) {
            val session = minimizedSession ?: return@AnimatedVisibility
            Surface(
                color = NuvioSurfaceElevated,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        vm.expandPlayer()
                        navController.navigate(AppRoute.Player.route)
                    }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AsyncImage(
                        model = session.backdropUrl ?: session.posterUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(width = 56.dp, height = 34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(NuvioSurface)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = session.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = NuvioTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Tap to resume • ${session.subtitleLabel}",
                            fontSize = 11.sp,
                            color = NuvioTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = {
                            vm.expandPlayer()
                            navController.navigate(AppRoute.Player.route)
                        },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = "Resume", tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(
                        onClick = { vm.clearPlayback() },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = NuvioTextSecondary)
                    }
                }
            }
        }

        if (showFloatingBar) {
            FloatingNavigationBar(
                items = floatingTabs,
                selectedRoute = currentRoute,
                activeProfile = activeProfile,
                onSelect = { tab ->
                    navController.navigate(tab.route) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                collapsed = navBarCollapsed,
                blurEnabled = settings.enableBlurEffects,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
    }

    // Long-Press Action Sheet (Nuvio MediaActionOverlay / ContinueWatchingActionSheet)
    val sheetItem = actionSheetItem
    if (sheetItem != null) {
        val inWatchlist = library.watchlist.any { it.id == sheetItem.id }
        val isWatched = sheetItem.id in library.watchedIds
        ModalBottomSheet(
            onDismissRequest = {
                actionSheetItem = null
                actionSheetProgress = null
            },
            containerColor = NuvioSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = sheetItem.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = NuvioTextPrimary
                )
                Text(
                    text = sheetItem.type.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = NuvioTextSecondary
                )
                Spacer(Modifier.height(4.dp))

                ActionSheetRow(
                    icon = Icons.Default.Info,
                    label = "Open Details",
                    onClick = {
                        val target = sheetItem
                        actionSheetItem = null
                        actionSheetProgress = null
                        vm.openDetail(target)
                        navController.navigate(AppRoute.Detail.route)
                    }
                )
                ActionSheetRow(
                    icon = if (inWatchlist) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                    label = if (inWatchlist) "Remove from Watchlist" else "Add to Watchlist",
                    onClick = {
                        vm.toggleWatchlist(sheetItem)
                        actionSheetItem = null
                        actionSheetProgress = null
                    }
                )
                ActionSheetRow(
                    icon = Icons.Default.CheckCircle,
                    label = if (isWatched) "Mark as Unwatched" else "Mark as Watched",
                    onClick = {
                        vm.toggleWatched(sheetItem.id)
                        actionSheetItem = null
                        actionSheetProgress = null
                    }
                )
                if (actionSheetProgress != null) {
                    ActionSheetRow(
                        icon = Icons.Default.Delete,
                        label = "Remove from Continue Watching",
                        onClick = {
                            vm.removeProgress(sheetItem.id)
                            actionSheetItem = null
                            actionSheetProgress = null
                        }
                    )
                }
                Spacer(Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun ActionSheetRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Surface(
        color = NuvioSurfaceElevated,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.titleMedium, color = NuvioTextPrimary)
        }
    }
}
