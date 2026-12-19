package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.ShahriarViewModel
import com.example.ui.components.resolvePoemDrawable
import com.example.ui.screens.BiographyScreen
import com.example.ui.screens.DownloadsScreen
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.FullPlayerScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PoemDetailScreen
import com.example.ui.screens.PoemsScreen
import com.example.ui.theme.OstadShahriarTheme

object AppRoutes {
    const val HOME = "home"
    const val POEMS = "poems"
    const val FAVORITES = "favorites"
    const val DOWNLOADS = "downloads"
    const val BIOGRAPHY = "biography"
    const val POEM_DETAIL = "poem_detail/{poemId}"
    const val FULL_PLAYER = "full_player"

    fun poemDetail(poemId: Long) = "poem_detail/$poemId"
}

private data class BottomNavTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as ShahriarApplication

        setContent {
            val viewModel: ShahriarViewModel = viewModel(
                factory = ShahriarViewModel.Factory(
                    app.repository,
                    app.preferences,
                    app.audioController
                )
            )
            val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()

            OstadShahriarTheme(themeMode = themeMode) {
                OstadShahriarApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun OstadShahriarApp(viewModel: ShahriarViewModel) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: AppRoutes.HOME

    // Request POST_NOTIFICATIONS on Android 13+ for Foreground Audio Notification controls
    val notificationPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* gracefully proceed either way */ }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val allPoems by viewModel.allPoems.collectAsStateWithLifecycle()
    val filteredPoems by viewModel.filteredPoems.collectAsStateWithLifecycle()
    val featuredPoems by viewModel.featuredPoems.collectAsStateWithLifecycle()
    val recentPoems by viewModel.recentPoems.collectAsStateWithLifecycle()
    val favoritePoems by viewModel.favoritePoems.collectAsStateWithLifecycle()
    val favoriteBeits by viewModel.favoriteBeits.collectAsStateWithLifecycle()
    val allDownloads by viewModel.allDownloads.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val sortOption by viewModel.sortOption.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val readerFont by viewModel.readerFont.collectAsStateWithLifecycle()
    val fontSizeSp by viewModel.fontSizeSp.collectAsStateWithLifecycle()
    val lastPoemId by viewModel.lastPoemId.collectAsStateWithLifecycle()
    val totalStorageBytes by viewModel.totalStorageBytes.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()

    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusBanner()
        }
    }

    LaunchedEffect(playbackState.errorMessage) {
        val err = playbackState.errorMessage
        if (!err.isNullOrBlank()) {
            snackbarHostState.showSnackbar(err)
            viewModel.audioController.clearError()
        }
    }

    val tabs = remember {
        listOf(
            BottomNavTab(AppRoutes.HOME, R.string.nav_home, Icons.Filled.Home, Icons.Outlined.Home),
            BottomNavTab(AppRoutes.POEMS, R.string.nav_poems, Icons.AutoMirrored.Filled.MenuBook, Icons.AutoMirrored.Outlined.MenuBook),
            BottomNavTab(AppRoutes.FAVORITES, R.string.nav_favorites, Icons.Filled.Favorite, Icons.Outlined.FavoriteBorder),
            BottomNavTab(AppRoutes.DOWNLOADS, R.string.nav_downloads, Icons.Filled.Download, Icons.Outlined.Download),
            BottomNavTab(AppRoutes.BIOGRAPHY, R.string.nav_biography, Icons.Filled.Info, Icons.Outlined.Info)
        )
    }

    val showChrome = currentRoute in setOf(
        AppRoutes.HOME,
        AppRoutes.POEMS,
        AppRoutes.FAVORITES,
        AppRoutes.DOWNLOADS,
        AppRoutes.BIOGRAPHY
    )

    val activeBeitsForPlayer by viewModel
        .observeBeits(playbackState.currentPoemId ?: -1L)
        .collectAsStateWithLifecycle(initialValue = emptyList())

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useRail && showChrome) {
                NavigationRail(modifier = Modifier.fillMaxHeight()) {
                    Spacer(modifier = Modifier.size(16.dp))
                    tabs.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationRailItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(AppRoutes.HOME) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = stringResource(tab.labelRes)
                                )
                            },
                            label = { Text(stringResource(tab.labelRes)) }
                        )
                    }
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (showChrome) {
                        Column {
                            AnimatedVisibility(visible = playbackState.hasAudioLoaded) {
                                MiniPlayerBar(
                                    title = playbackState.currentPoemTitle,
                                    imageResName = playbackState.currentPoemImage,
                                    isPlaying = playbackState.isPlaying,
                                    onTogglePlay = { viewModel.audioController.togglePlayPause() },
                                    onClick = { navController.navigate(AppRoutes.FULL_PLAYER) }
                                )
                            }
                            if (!useRail) {
                                NavigationBar {
                                    tabs.forEach { tab ->
                                        val selected = currentRoute == tab.route
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = {
                                                navController.navigate(tab.route) {
                                                    popUpTo(AppRoutes.HOME) { saveState = true }
                                                    launchSingleTop = true
                                                    restoreState = true
                                                }
                                            },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = stringResource(tab.labelRes)
                                                )
                                            },
                                            label = {
                                                Text(
                                                    text = stringResource(tab.labelRes),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                NavHost(
                    navController = navController,
                    startDestination = AppRoutes.HOME,
                    modifier = Modifier.fillMaxSize()
                ) {
                    composable(AppRoutes.HOME) {
                        HomeScreen(
                            featuredPoems = featuredPoems,
                            recentPoems = recentPoems,
                            favoritePoems = favoritePoems,
                            allPoems = allPoems,
                            lastPoemId = lastPoemId,
                            themeMode = themeMode,
                            onToggleTheme = { viewModel.cycleThemeMode() },
                            onOpenPoem = { poemId ->
                                viewModel.onOpenPoem(poemId)
                                navController.navigate(AppRoutes.poemDetail(poemId))
                            },
                            onToggleFavorite = { viewModel.togglePoemFavorite(it) },
                            onNavigateToPoems = { category ->
                                if (category != null) viewModel.selectCategory(category)
                                navController.navigate(AppRoutes.POEMS) {
                                    popUpTo(AppRoutes.HOME) { saveState = true }
                                    launchSingleTop = true
                                }
                            },
                            onNavigateToBiography = {
                                navController.navigate(AppRoutes.BIOGRAPHY) {
                                    popUpTo(AppRoutes.HOME) { saveState = true }
                                    launchSingleTop = true
                                }
                            },
                            onNavigateToFavorites = {
                                navController.navigate(AppRoutes.FAVORITES) {
                                    popUpTo(AppRoutes.HOME) { saveState = true }
                                    launchSingleTop = true
                                }
                            },
                            contentPadding = innerPadding
                        )
                    }

                    composable(AppRoutes.POEMS) {
                        PoemsScreen(
                            poems = filteredPoems,
                            selectedCategory = selectedCategory,
                            searchQuery = searchQuery,
                            sortOption = sortOption,
                            onCategorySelected = { viewModel.selectCategory(it) },
                            onSearchQueryChange = { viewModel.updateSearchQuery(it) },
                            onToggleSort = { viewModel.toggleSortOption() },
                            onOpenPoem = { poemId ->
                                viewModel.onOpenPoem(poemId)
                                navController.navigate(AppRoutes.poemDetail(poemId))
                            },
                            onToggleFavorite = { viewModel.togglePoemFavorite(it) },
                            contentPadding = innerPadding
                        )
                    }

                    composable(AppRoutes.FAVORITES) {
                        FavoritesScreen(
                            favoritePoems = favoritePoems,
                            favoriteBeits = favoriteBeits,
                            allPoems = allPoems,
                            onOpenPoem = { poemId ->
                                viewModel.onOpenPoem(poemId)
                                navController.navigate(AppRoutes.poemDetail(poemId))
                            },
                            onTogglePoemFavorite = { viewModel.togglePoemFavorite(it) },
                            onToggleBeitFavorite = { viewModel.toggleBeitFavorite(it) },
                            onMessage = { msg -> viewModel.showMessage(msg) },
                            contentPadding = innerPadding
                        )
                    }

                    composable(AppRoutes.DOWNLOADS) {
                        DownloadsScreen(
                            allPoems = allPoems,
                            downloads = allDownloads,
                            totalStorageBytes = totalStorageBytes,
                            onImportLocalAudio = { poemId, uri -> viewModel.importLocalAudio(poemId, uri) },
                            onDownloadFromUrl = { poemId, url -> viewModel.downloadAudioFromUrl(poemId, url) },
                            onDeleteAudio = { poemId -> viewModel.removeAudio(poemId) },
                            onClearAll = { viewModel.clearAllDownloads() },
                            onOpenAndPlayPoem = { poemId ->
                                viewModel.onOpenPoem(poemId)
                                viewModel.playPoem(poemId)
                                navController.navigate(AppRoutes.poemDetail(poemId))
                            },
                            contentPadding = innerPadding
                        )
                    }

                    composable(AppRoutes.BIOGRAPHY) {
                        BiographyScreen(contentPadding = innerPadding)
                    }

                    composable(
                        route = AppRoutes.POEM_DETAIL,
                        arguments = listOf(navArgument("poemId") { type = NavType.LongType })
                    ) { entry ->
                        val poemId = entry.arguments?.getLong("poemId") ?: -1L
                        val poem by viewModel.observePoem(poemId).collectAsStateWithLifecycle(initialValue = null)
                        val beits by viewModel.observeBeits(poemId).collectAsStateWithLifecycle(initialValue = emptyList())
                        val dlState by viewModel.observeDownload(poemId).collectAsStateWithLifecycle(initialValue = null)

                        LaunchedEffect(poemId, beits) {
                            if (beits.isNotEmpty()) {
                                viewModel.audioController.updateCurrentBeits(poemId, beits)
                            }
                        }

                        PoemDetailScreen(
                            poem = poem,
                            beits = beits,
                            downloadState = dlState,
                            playbackState = playbackState,
                            readerFont = readerFont,
                            fontSizeSp = fontSizeSp,
                            onBack = { navController.popBackStack() },
                            onTogglePoemFavorite = { viewModel.togglePoemFavorite(it) },
                            onToggleBeitFavorite = { viewModel.toggleBeitFavorite(it) },
                            onFontSelected = { viewModel.setReaderFont(it) },
                            onFontSizeChange = { viewModel.setFontSizeSp(it) },
                            onPlayThisPoem = { viewModel.playPoem(it) },
                            onTogglePlayPause = { viewModel.audioController.togglePlayPause() },
                            onSeekTo = { viewModel.audioController.seekTo(it) },
                            onSeekRelative = { viewModel.audioController.seekRelative(it) },
                            onSeekToBeit = { viewModel.audioController.seekToBeit(it) },
                            onPrevBeit = { viewModel.audioController.skipToPreviousBeit() },
                            onNextBeit = { viewModel.audioController.skipToNextBeit() },
                            onSpeedChange = { viewModel.audioController.setPlaybackSpeed(it) },
                            onCycleRepeat = { viewModel.audioController.cycleRepeatMode() },
                            onOpenFullPlayer = { navController.navigate(AppRoutes.FULL_PLAYER) },
                            onImportLocalAudio = { id, uri -> viewModel.importLocalAudio(id, uri) },
                            onDownloadAudioUrl = { id, url -> viewModel.downloadAudioFromUrl(id, url) },
                            onSaveTimestamp = { pId, bId, s, e -> viewModel.saveBeitTimestamp(pId, bId, s, e) },
                            onAutoDistributeTimestamps = { pId, dur -> viewModel.autoDistributeTimestamps(pId, dur) },
                            onMessage = { msg -> viewModel.showMessage(msg) }
                        )
                    }

                    composable(AppRoutes.FULL_PLAYER) {
                        FullPlayerScreen(
                            playbackState = playbackState,
                            currentBeits = activeBeitsForPlayer,
                            onBack = { navController.popBackStack() },
                            onTogglePlayPause = { viewModel.audioController.togglePlayPause() },
                            onStop = { viewModel.audioController.stop() },
                            onSeekTo = { viewModel.audioController.seekTo(it) },
                            onSeekRelative = { viewModel.audioController.seekRelative(it) },
                            onPrevPoem = { viewModel.audioController.playPreviousPoemIfAvailable() },
                            onNextPoem = { viewModel.audioController.playNextPoemIfAvailable() },
                            onSpeedChange = { viewModel.audioController.setPlaybackSpeed(it) },
                            onCycleRepeat = { viewModel.audioController.cycleRepeatMode() },
                            onToggleShuffle = { viewModel.audioController.toggleShuffle() },
                            onVolumeChange = { viewModel.audioController.setVolume(it) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniPlayerBar(
    title: String,
    imageResName: String,
    isPlaying: Boolean,
    onTogglePlay: () -> Unit,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 4.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        tonalElevation = 4.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(resolvePoemDrawable(imageResName)),
                contentDescription = title,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp)),
                contentScale = ContentScale.Crop
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isPlaying) "در حال پخش • لمس برای مدیاپلیر کامل" else "متوقف شده",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                )
            }
            IconButton(onClick = onTogglePlay) {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = "پخش یا توقف"
                )
            }
        }
    }
}
