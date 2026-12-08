package com.zelretch.aniiiiict.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.zelretch.aniiiiict.BuildConfig
import com.zelretch.aniiiiict.MainUiState
import com.zelretch.aniiiiict.MainViewModel
import com.zelretch.aniiiiict.R
import com.zelretch.aniiiiict.ui.animedetail.AnimeDetailScreen
import com.zelretch.aniiiiict.ui.animedetail.AnimeDetailViewModel
import com.zelretch.aniiiiict.ui.auth.AuthScreen
import com.zelretch.aniiiiict.ui.base.UiState
import com.zelretch.aniiiiict.ui.common.AnnictStatusViewModel
import com.zelretch.aniiiiict.ui.common.components.AnnictOutageBanner
import com.zelretch.aniiiiict.ui.history.HistoryScreen
import com.zelretch.aniiiiict.ui.history.HistoryScreenActions
import com.zelretch.aniiiiict.ui.history.HistoryViewModel
import com.zelretch.aniiiiict.ui.library.LibraryScreen
import com.zelretch.aniiiiict.ui.library.LibraryViewModel
import com.zelretch.aniiiiict.ui.search.SearchScreen
import com.zelretch.aniiiiict.ui.search.SearchScreenActions
import com.zelretch.aniiiiict.ui.search.SearchViewModel
import com.zelretch.aniiiiict.ui.settings.SettingsScreen
import com.zelretch.aniiiiict.ui.settings.SettingsViewModel
import com.zelretch.aniiiiict.ui.stats.StatsScreen
import com.zelretch.aniiiiict.ui.stats.StatsViewModel
import com.zelretch.aniiiiict.ui.track.TrackScreen
import com.zelretch.aniiiiict.ui.track.TrackViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val LAUNCH_DELAY: Long = 100

@Composable
fun AppNavigation(mainViewModel: MainViewModel) {
    val navController = rememberNavController()
    val mainUiState by mainViewModel.uiState.collectAsState()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val items = listOf(Screen.Library, Screen.Search, Screen.History, Screen.Stats, Screen.Settings)
    val selectedItem = navController.currentBackStackEntryAsState().value?.destination?.route

    // Track drawer state for potential future implementation
    val shouldRestoreDrawerOpen = remember { mutableStateOf(false) }

    // Determine initial destination based on authentication state
    val startDestination = when {
        mainUiState.isLoading -> "loading"
        mainUiState.isAuthenticated -> "track"
        else -> "auth"
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            AppDrawerContent(
                items = items,
                selectedRoute = selectedItem,
                onItemClick = { item ->
                    // Remember if drawer was open when navigating from track screen
                    if (selectedItem == "track" && drawerState.isOpen) {
                        shouldRestoreDrawerOpen.value = true
                    }
                    scope.launch { drawerState.close() }
                    navController.navigate(item.route) {
                        popUpTo(navController.graph.startDestinationId) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            )
        }
    ) {
        AuthNavigationEffect(navController = navController, mainUiState = mainUiState)

        // Handle drawer state restoration when returning to track screen
        LaunchedEffect(selectedItem) {
            // If we're returning to track screen and should restore drawer
            if (selectedItem == "track" && shouldRestoreDrawerOpen.value) {
                // Use a coroutine to handle the drawer opening with proper timing
                delay(LAUNCH_DELAY) // Small delay to ensure screen is rendered
                drawerState.open()
                shouldRestoreDrawerOpen.value = false
            }
        }

        val annictStatusViewModel: AnnictStatusViewModel = hiltViewModel()
        val isAnnictDown by annictStatusViewModel.isAnnictDown.collectAsState()

        Column(modifier = Modifier.fillMaxSize()) {
            if (isAnnictDown) {
                AnnictOutageBanner()
            }
            // バナー表示中はステータスバー分の余白をバナー側で取るので、各画面のTopAppBarには二重に付けない
            Box(
                modifier = Modifier
                    .weight(1f)
                    .then(if (isAnnictDown) Modifier.consumeWindowInsets(WindowInsets.statusBars) else Modifier)
            ) {
                AppNavHost(
                    navController = navController,
                    startDestination = startDestination,
                    mainUiState = mainUiState,
                    onLoginClick = { mainViewModel.startAuth() },
                    onMenuClick = {
                        scope.launch {
                            drawerState.open()
                        }
                    },
                    onLoggedOut = { mainViewModel.checkAuthentication() }
                )
            }
        }
    }
}

@Composable
private fun AppDrawerContent(items: List<Screen>, selectedRoute: String?, onItemClick: (Screen) -> Unit) {
    ModalDrawerSheet(
        modifier = Modifier.width(280.dp) // Limit drawer width for better UX
    ) {
        DrawerHeader()

        items.forEach { item ->
            NavigationDrawerItem(
                icon = { Icon(item.icon, contentDescription = null) },
                label = { Text(item.title) },
                selected = item.route == selectedRoute,
                onClick = { onItemClick(item) },
                modifier = Modifier.padding(horizontal = 12.dp)
            )
        }
    }
}

/**
 * 認証状態が変わったら、対応する画面へ遷移する
 */
@Composable
private fun AuthNavigationEffect(navController: NavHostController, mainUiState: MainUiState) {
    LaunchedEffect(mainUiState.isAuthenticated, mainUiState.isLoading) {
        val currentRoute = navController.currentDestination?.route
        when {
            !mainUiState.isLoading && mainUiState.isAuthenticated && currentRoute != "track" -> {
                navController.navigate("track") {
                    popUpTo(0) { inclusive = true }
                }
            }
            !mainUiState.isLoading && !mainUiState.isAuthenticated && currentRoute != "auth" -> {
                navController.navigate("auth") {
                    popUpTo(0) { inclusive = true }
                }
            }
        }
    }
}

@Composable
private fun AppNavHost(
    navController: NavHostController,
    startDestination: String,
    mainUiState: MainUiState,
    onLoginClick: () -> Unit,
    onMenuClick: () -> Unit,
    onLoggedOut: () -> Unit
) {
    NavHost(navController = navController, startDestination = startDestination) {
        composable("loading") {
            LoadingScreen()
        }
        composable("auth") {
            AuthScreen(uiState = mainUiState, onLoginClick = onLoginClick)
        }
        composable("track") {
            val trackViewModel: TrackViewModel = hiltViewModel<TrackViewModel>()
            val trackUiState by trackViewModel.uiState.collectAsState()
            TrackScreen(
                viewModel = trackViewModel,
                uiState = trackUiState,
                onRecordEpisode = { id, workId, status ->
                    trackViewModel.recordEpisode(
                        id,
                        workId,
                        status
                    )
                },
                onRefresh = { trackViewModel.refresh() },
                onMenuClick = onMenuClick,
                onShowAnimeDetail = { programWithWork ->
                    navController.navigate("anime_detail/${programWithWork.work.id}")
                }
            )
        }
        composable("history") {
            val historyViewModel: HistoryViewModel = hiltViewModel<HistoryViewModel>()
            val historyUiState by historyViewModel.uiState.collectAsState()
            val actions = HistoryScreenActions(
                onNavigateBack = { navController.navigateUp() },
                onRetry = { historyViewModel.loadRecords() },
                onDeleteRecord = { historyViewModel.deleteRecord(it) },
                onRefresh = { historyViewModel.loadRecords() },
                onLoadNextPage = { historyViewModel.loadNextPage() },
                onSearchQueryChange = { historyViewModel.updateSearchQuery(it) },
                onRecordClick = { historyViewModel.showRecordDetail(it) },
                onDismissRecordDetail = { historyViewModel.hideRecordDetail() }
            )
            HistoryScreen(uiState = historyUiState, actions = actions)
        }
        composable("library") {
            val libraryViewModel: LibraryViewModel = hiltViewModel<LibraryViewModel>()
            val libraryUiState by libraryViewModel.uiState.collectAsState()
            LibraryScreen(
                viewModel = libraryViewModel,
                uiState = libraryUiState,
                onNavigateBack = { navController.navigateUp() },
                onNavigateToDetail = { workId ->
                    navController.navigate("anime_detail/$workId")
                }
            )
        }
        composable("search") {
            val searchViewModel: SearchViewModel = hiltViewModel<SearchViewModel>()
            val searchUiState by searchViewModel.uiState.collectAsState()
            val actions = SearchScreenActions(
                onNavigateBack = { navController.navigateUp() },
                onQueryChange = { searchViewModel.updateQuery(it) },
                onPreviousSeason = { searchViewModel.previousSeason() },
                onNextSeason = { searchViewModel.nextSeason() },
                onRetry = { searchViewModel.retry() },
                onLoadMore = { searchViewModel.loadMore() },
                onWorkClick = { workId -> navController.navigate("anime_detail/$workId") }
            )
            SearchScreen(uiState = searchUiState, actions = actions)
        }
        composable("anime_detail/{workId}") { backStackEntry ->
            AnimeDetailDestination(navController = navController, backStackEntry = backStackEntry)
        }
        composable("stats") {
            val statsViewModel = hiltViewModel<StatsViewModel>()
            val statsUiState by statsViewModel.uiState.collectAsState()
            StatsScreen(
                uiState = statsUiState,
                onYearSelect = { statsViewModel.selectYear(it) },
                onMetricSelect = { statsViewModel.selectMetric(it) },
                onRetry = { statsViewModel.refresh() },
                onNavigateBack = { navController.navigateUp() }
            )
        }
        composable("settings") {
            val settingsViewModel = hiltViewModel<SettingsViewModel>()
            val syncStatus by settingsViewModel.syncStatus.collectAsState()
            val themeMode by settingsViewModel.themeMode.collectAsState()
            val isLoggedOut by settingsViewModel.isLoggedOut.collectAsState()
            LaunchedEffect(isLoggedOut) {
                if (isLoggedOut) onLoggedOut()
            }
            SettingsScreen(
                syncStatus = syncStatus,
                themeMode = themeMode,
                onSyncLibrary = { settingsViewModel.syncLibrary() },
                onThemeModeChange = { settingsViewModel.setThemeMode(it) },
                onLogout = { settingsViewModel.logout() },
                onNavigateBack = { navController.navigateUp() }
            )
        }
    }
}

@Composable
private fun AnimeDetailDestination(navController: NavHostController, backStackEntry: NavBackStackEntry) {
    val workId = backStackEntry.arguments?.getString("workId") ?: ""
    val trackBackStackEntry = remember(backStackEntry) {
        runCatching { navController.getBackStackEntry("track") }.getOrNull()
    }
    val libraryBackStackEntry = remember(backStackEntry) {
        runCatching { navController.getBackStackEntry("library") }.getOrNull()
    }
    val trackViewModel: TrackViewModel? = trackBackStackEntry?.let { hiltViewModel(it) }
    val libraryViewModel: LibraryViewModel? = libraryBackStackEntry?.let { hiltViewModel(it) }
    val detailViewModel: AnimeDetailViewModel = hiltViewModel()
    val programWithWork = trackViewModel?.getProgramWithWork(workId)

    // 画面を閉じる際、この画面でステータス/優先度を変更していれば遷移元へ反映する
    val onClose: () -> Unit = {
        val detailData = (detailViewModel.uiState.value as? UiState.Success)?.data
        if (detailData?.statusChanged == true) {
            trackViewModel?.refresh()
            libraryViewModel?.onWorkStatusChanged(workId, detailData.selectedStatus)
        }
        if (detailData?.priorityChanged == true) {
            libraryViewModel?.onPriorityChanged()
        }
        navController.navigateUp()
    }

    // システムバック（ジェスチャー/戻るボタン）でも反映されるようにする
    BackHandler(onBack = onClose)

    AnimeDetailScreen(
        workId = workId,
        programWithWork = programWithWork,
        onNavigateBack = onClose,
        onNavigateToWork = { relatedWorkId ->
            navController.navigate("anime_detail/$relatedWorkId")
        },
        viewModel = detailViewModel
    )
}

@Composable
private fun LoadingScreen() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            CircularProgressIndicator()
        }
    }
}

@Composable
private fun DrawerHeader() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // App logo
        Image(
            painter = painterResource(id = R.mipmap.ic_launcher_foreground),
            contentDescription = "App Logo",
            modifier = Modifier.size(72.dp)
        )

        Spacer(modifier = Modifier.height(12.dp))

        // App name
        Text(
            text = "Aniiiiict",
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(4.dp))

        // Version information
        Text(
            text = "v${BuildConfig.VERSION_NAME}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(16.dp))
    }
}
