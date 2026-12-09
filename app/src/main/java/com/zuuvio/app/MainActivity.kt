package com.zuuvio.app

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.zuuvio.app.ui.components.FloatingNavItem
import com.zuuvio.app.ui.components.FloatingNavigationBar
import com.zuuvio.app.ui.screens.AddonsScreen
import com.zuuvio.app.ui.screens.DetailScreen
import com.zuuvio.app.ui.screens.HomeScreen
import com.zuuvio.app.ui.screens.LibraryScreen
import com.zuuvio.app.ui.screens.PlayerScreen
import com.zuuvio.app.ui.screens.ProfilePickerScreen
import com.zuuvio.app.ui.screens.SearchScreen
import com.zuuvio.app.ui.screens.SettingsScreen
import com.zuuvio.app.ui.theme.NuvioBg
import com.zuuvio.app.ui.theme.NuvioTheme
import com.zuuvio.app.ui.viewmodel.MainViewModel

private sealed class AppRoute(val route: String, val label: String, val icon: ImageVector? = null) {
    data object Home : AppRoute("home", "Home", Icons.Default.Home)
    data object Search : AppRoute("search", "Search", Icons.Default.Search)
    data object Library : AppRoute("library", "Library", Icons.Default.Bookmarks)
    data object Settings : AppRoute("settings", "Settings", Icons.Default.Settings)
    data object Addons : AppRoute("addons", "Addons")
    data object Detail : AppRoute("detail", "Detail")
    data object Player : AppRoute("player", "Player")
    data object Profiles : AppRoute("profiles", "Profiles")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )

        val app = application as ZuuvioApplication
        setContent {
            val vm: MainViewModel = viewModel(
                factory = MainViewModel.Factory(app.preferencesRepository, app.mediaRepository)
            )
            val settings by vm.settings.collectAsState()
            NuvioTheme(accentColor = Color(settings.resolvedAccentColorHex())) {
                NuvioAppRoot(vm)
            }
        }
    }
}

@Composable
private fun NuvioAppRoot(vm: MainViewModel) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val profiles by vm.profiles.collectAsState()
    val activeProfile by vm.activeProfile.collectAsState()
    val addons by vm.addons.collectAsState()
    val settings by vm.settings.collectAsState()
    val library by vm.activeLibrary.collectAsState()
    val homeRows by vm.homeRows.collectAsState()
    val isHomeLoading by vm.isHomeLoading.collectAsState()
    val searchResults by vm.searchResults.collectAsState()
    val isSearching by vm.isSearching.collectAsState()
    val detailState by vm.detailState.collectAsState()
    val activePlayback by vm.activePlayback.collectAsState()
    val addonMessage by vm.addonMessage.collectAsState()
    val settingsMessage by vm.settingsMessage.collectAsState()
    val exportedBackupJson by vm.exportedBackupJson.collectAsState()

    val floatingTabs = listOf(
        FloatingNavItem(AppRoute.Home.route, AppRoute.Home.label, Icons.Default.Home),
        FloatingNavItem(AppRoute.Search.route, AppRoute.Search.label, Icons.Default.Search),
        FloatingNavItem(AppRoute.Library.route, AppRoute.Library.label, Icons.Default.Bookmarks),
        FloatingNavItem(AppRoute.Settings.route, AppRoute.Settings.label, Icons.Default.Settings)
    )
    val showFloatingBar = currentRoute in floatingTabs.map { it.route }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NuvioBg)
    ) {
        NavHost(
            navController = navController,
            startDestination = AppRoute.Home.route,
            modifier = Modifier.fillMaxSize()
        ) {
            composable(AppRoute.Home.route) {
                HomeScreen(
                    activeProfile = activeProfile,
                    settings = settings,
                    rows = homeRows,
                    library = library,
                    isLoading = isHomeLoading,
                    onRefresh = vm::refreshHome,
                    onItemClick = { item ->
                        vm.openDetail(item)
                        navController.navigate(AppRoute.Detail.route)
                    },
                    onToggleWatchlist = vm::toggleWatchlist,
                    onResumeProgress = { progress ->
                        vm.resumeWatchProgress(progress)
                        navController.navigate(AppRoute.Player.route)
                    },
                    onSwitchProfileClick = { navController.navigate(AppRoute.Profiles.route) },
                    onOpenAddons = { navController.navigate(AppRoute.Addons.route) }
                )
            }

            composable(AppRoute.Search.route) {
                SearchScreen(
                    results = searchResults,
                    isSearching = isSearching,
                    onSearch = vm::search,
                    onItemClick = { item ->
                        vm.openDetail(item)
                        navController.navigate(AppRoute.Detail.route)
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
                    onResumeProgress = { progress ->
                        vm.resumeWatchProgress(progress)
                        navController.navigate(AppRoute.Player.route)
                    },
                    onRemoveProgress = vm::removeProgress
                )
            }

            composable(AppRoute.Settings.route) {
                SettingsScreen(
                    activeProfile = activeProfile,
                    addonsCount = addons.size,
                    settings = settings,
                    statusMessage = settingsMessage,
                    exportedBackupJson = exportedBackupJson,
                    onSaveSettings = vm::saveSettings,
                    onResetSettings = vm::resetAllSettings,
                    onOpenProfiles = { navController.navigate(AppRoute.Profiles.route) },
                    onOpenAddons = { navController.navigate(AppRoute.Addons.route) },
                    onClearHistory = vm::clearWatchHistory,
                    onClearImageCache = vm::clearImageCache,
                    onExportBackup = vm::exportBackup,
                    onDismissExportedBackup = vm::clearExportedBackup,
                    onImportBackup = vm::importBackup
                )
            }

            composable(AppRoute.Addons.route) {
                AddonsScreen(
                    addons = addons,
                    statusMessage = addonMessage,
                    onBack = { navController.popBackStack() },
                    onInstallAddon = vm::installAddon,
                    onToggleAddon = vm::toggleAddon,
                    onRemoveAddon = vm::removeAddon
                )
            }

            composable(AppRoute.Detail.route) {
                val detailItemId = detailState.detail?.item?.id
                val isInWatchlist = detailItemId != null && library.watchlist.any { it.id == detailItemId }
                DetailScreen(
                    state = detailState,
                    isInWatchlist = isInWatchlist,
                    useExternalPlayer = settings.useExternalPlayer,
                    showCastRow = settings.showCastRow,
                    onBack = { navController.popBackStack() },
                    onToggleWatchlist = vm::toggleWatchlist,
                    onSelectSeason = vm::selectSeason,
                    onFetchMovieStreams = vm::fetchStreamsForMovie,
                    onFetchEpisodeStreams = vm::fetchStreamsForEpisode,
                    onPlayStream = { stream ->
                        vm.startPlayback(stream)
                        navController.navigate(AppRoute.Player.route)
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
                        }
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
                    onDeleteProfile = vm::deleteProfile
                )
            }
        }

        if (showFloatingBar) {
            FloatingNavigationBar(
                items = floatingTabs,
                selectedRoute = currentRoute,
                onSelect = { tab ->
                    navController.navigate(tab.route) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}
