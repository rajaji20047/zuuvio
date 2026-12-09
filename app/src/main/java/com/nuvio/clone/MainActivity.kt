package com.nuvio.clone

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.nuvio.clone.ui.screens.AddonsScreen
import com.nuvio.clone.ui.screens.DetailScreen
import com.nuvio.clone.ui.screens.HomeScreen
import com.nuvio.clone.ui.screens.LibraryScreen
import com.nuvio.clone.ui.screens.PlayerScreen
import com.nuvio.clone.ui.screens.ProfilePickerScreen
import com.nuvio.clone.ui.screens.SearchScreen
import com.nuvio.clone.ui.screens.SettingsScreen
import com.nuvio.clone.ui.theme.NuvioBg
import com.nuvio.clone.ui.theme.NuvioSurface
import com.nuvio.clone.ui.theme.NuvioTheme
import com.nuvio.clone.ui.viewmodel.MainViewModel

private sealed class AppRoute(val route: String, val label: String, val icon: ImageVector? = null) {
    data object Home : AppRoute("home", "Home", Icons.Default.Home)
    data object Search : AppRoute("search", "Search", Icons.Default.Search)
    data object Library : AppRoute("library", "Library", Icons.Default.Bookmarks)
    data object Addons : AppRoute("addons", "Addons", Icons.Default.Extension)
    data object Settings : AppRoute("settings", "Settings", Icons.Default.Settings)
    data object Detail : AppRoute("detail", "Detail")
    data object Player : AppRoute("player", "Player")
    data object Profiles : AppRoute("profiles", "Profiles")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as NuvioApplication
        setContent {
            val vm: MainViewModel = viewModel(
                factory = MainViewModel.Factory(app.preferencesRepository, app.mediaRepository)
            )
            val settings by vm.settings.collectAsState()
            NuvioTheme(accentColor = Color(settings.accentPreset.colorHex)) {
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

    val bottomTabs = listOf(
        AppRoute.Home,
        AppRoute.Search,
        AppRoute.Library,
        AppRoute.Addons,
        AppRoute.Settings
    )
    val showBottomBar = currentRoute in bottomTabs.map { it.route }

    Scaffold(
        containerColor = NuvioBg,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(containerColor = NuvioSurface) {
                    bottomTabs.forEach { tab ->
                        val selected = navBackStackEntry?.destination?.hierarchy?.any { it.route == tab.route } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { tab.icon?.let { Icon(it, contentDescription = tab.label) } },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            NavHost(
                navController = navController,
                startDestination = AppRoute.Home.route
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
                        onSwitchProfileClick = { navController.navigate(AppRoute.Profiles.route) }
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

                composable(AppRoute.Addons.route) {
                    AddonsScreen(
                        addons = addons,
                        statusMessage = addonMessage,
                        onInstallAddon = vm::installAddon,
                        onToggleAddon = vm::toggleAddon,
                        onRemoveAddon = vm::removeAddon
                    )
                }

                composable(AppRoute.Settings.route) {
                    SettingsScreen(
                        activeProfile = activeProfile,
                        settings = settings,
                        statusMessage = settingsMessage,
                        exportedBackupJson = exportedBackupJson,
                        onSaveSettings = vm::saveSettings,
                        onOpenProfiles = { navController.navigate(AppRoute.Profiles.route) },
                        onClearHistory = vm::clearWatchHistory,
                        onClearImageCache = vm::clearImageCache,
                        onExportBackup = vm::exportBackup,
                        onDismissExportedBackup = vm::clearExportedBackup,
                        onImportBackup = vm::importBackup
                    )
                }

                composable(AppRoute.Detail.route) {
                    val detailItemId = detailState.detail?.item?.id
                    val isInWatchlist = detailItemId != null && library.watchlist.any { it.id == detailItemId }
                    DetailScreen(
                        state = detailState,
                        isInWatchlist = isInWatchlist,
                        useExternalPlayer = settings.useExternalPlayer,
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
        }
    }
}
