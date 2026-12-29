package com.lumatube.app.ui.navigation

import android.app.Activity
import android.content.pm.ActivityInfo
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import com.lumatube.app.ui.motion.LumaHaptics
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.geometry.Offset
import androidx.compose.animation.core.Animatable
import com.lumatube.app.ui.motion.tactilePress
import com.lumatube.app.ui.motion.LumaMotion
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.lumatube.app.ui.theme.LumaGlassBorder
import com.lumatube.app.ui.theme.LumaGlassFill
import com.lumatube.app.ui.theme.LumaGradientBrush
import com.lumatube.app.ui.theme.LumaPink
import com.lumatube.app.ui.theme.LumaTextMuted
import com.lumatube.app.ui.theme.LocalLumaTokens
import com.lumatube.app.ui.theme.lumaGlass
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.lumatube.app.R
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.lumatube.app.data.model.AppSettings
import com.lumatube.app.data.model.VideoItem
import com.lumatube.app.di.AppContainer
import com.lumatube.app.ui.channel.ChannelScreen
import com.lumatube.app.ui.channel.ChannelViewModel
import com.lumatube.app.ui.home.HomeScreen
import com.lumatube.app.ui.home.HomeViewModel
import com.lumatube.app.ui.library.LibraryScreen
import com.lumatube.app.ui.library.LibraryViewModel
import com.lumatube.app.ui.player.AddToPlaylistDialog
import com.lumatube.app.ui.player.ExpandablePlayerSheet
import com.lumatube.app.ui.player.MiniPlayerBar
import com.lumatube.app.ui.player.PlayerViewModel
import com.lumatube.app.ui.search.SearchScreen
import com.lumatube.app.ui.search.SearchViewModel
import com.lumatube.app.ui.settings.AboutSettingsScreen
import com.lumatube.app.ui.settings.AccountSettingsScreen
import com.lumatube.app.ui.settings.GoogleLoginScreen
import com.lumatube.app.ui.settings.AppearanceSettingsScreen
import com.lumatube.app.ui.settings.BackupSettingsScreen
import com.lumatube.app.ui.settings.ContentSettingsScreen
import com.lumatube.app.ui.settings.PlayerSettingsScreen
import com.lumatube.app.ui.settings.SettingsScreen
import com.lumatube.app.ui.settings.SettingsViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LumaTubeAppRoot(
    container: AppContainer,
    onEnterPip: () -> Unit
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val context = LocalContext.current
    val activity = context as? Activity
    val scope = rememberCoroutineScope()

    val appSettings by container.settingsDataStore.settings.collectAsStateWithLifecycle(initialValue = AppSettings())
    val googleCookie by container.settingsDataStore.googleCookie.collectAsStateWithLifecycle(initialValue = "")
    val accountName by container.settingsDataStore.accountName.collectAsStateWithLifecycle(initialValue = "")
    val accountHandle by container.settingsDataStore.accountHandle.collectAsStateWithLifecycle(initialValue = "")
    val accountAvatarUrl by container.settingsDataStore.accountAvatarUrl.collectAsStateWithLifecycle(initialValue = "")
    LaunchedEffect(googleCookie) { container.setSessionCookie(googleCookie) }

    val playerViewModel: PlayerViewModel = viewModel(
        factory = PlayerViewModel.Factory(
            playerController = container.playerController,
            libraryRepository = container.libraryRepository,
            settingsDataStore = container.settingsDataStore,
            returnYouTubeDislikeApi = container.returnYouTubeDislikeApi
        )
    )
    val playerState by playerViewModel.playerState.collectAsStateWithLifecycle()

    val settingsViewModel: SettingsViewModel = viewModel(
        factory = SettingsViewModel.Factory(
            settingsDataStore = container.settingsDataStore,
            backupManager = container.backupManager,
            libraryRepository = container.libraryRepository
        )
    )

    var isFullscreen by remember { mutableStateOf(false) }
    var menuVideo by remember { mutableStateOf<VideoItem?>(null) }
    var playlistTargetVideo by remember { mutableStateOf<VideoItem?>(null) }

    LaunchedEffect(isFullscreen) {
        val window = activity?.window ?: return@LaunchedEffect
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        if (isFullscreen) {
            activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    BackHandler(enabled = playerState.isExpanded) {
        if (isFullscreen) {
            isFullscreen = false
        } else {
            container.playerController.collapsePlayer()
        }
    }

    val topLevelRoutes = buildSet {
        add(AppRoutes.HOME)
        add(AppRoutes.SEARCH)
        add(AppRoutes.LIBRARY)
        add(AppRoutes.SETTINGS)
    }
    val navigateTopLevel: (String) -> Unit = { route ->
        if (route == AppRoutes.HOME) {
            if (!navController.popBackStack(AppRoutes.HOME, inclusive = false)) {
                navController.navigate(AppRoutes.HOME) {
                    launchSingleTop = true
                }
            }
        } else {
            navController.navigate(route) {
                popUpTo(AppRoutes.HOME) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }
    val showBottomBar = currentRoute in topLevelRoutes
    val hasActiveVideo = playerState.currentVideo != null
    val miniPlayerHeight = if (hasActiveVideo && !playerState.isExpanded) 74.dp else 0.dp

    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val maxBarHidePx = remember(density) { with(density) { 112.dp.toPx() } }
    var bottomBarVisible by remember { mutableStateOf(true) }
    LaunchedEffect(currentRoute) { bottomBarVisible = true }
    val bottomBarOffsetY by animateFloatAsState(
        targetValue = if (bottomBarVisible) 0f else maxBarHidePx,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
        label = "bottom_bar_autohide"
    )
    val barNestedScroll = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y < -12f && bottomBarVisible) {
                    bottomBarVisible = false
                } else if (available.y > 12f && !bottomBarVisible) {
                    bottomBarVisible = true
                }
                return Offset.Zero
            }
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.fillMaxSize()
    ) {
        Box(modifier = Modifier.fillMaxSize().nestedScroll(barNestedScroll)) {
            Scaffold(
                bottomBar = {
                    if (showBottomBar) {
                        Column {
                            val sharedPlayerSpring = spring<androidx.compose.ui.unit.IntOffset>(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                            AnimatedVisibility(
                                visible = hasActiveVideo && !playerState.isExpanded,
                                enter = slideInVertically(initialOffsetY = { it }, animationSpec = sharedPlayerSpring) + fadeIn(LumaMotion.OverlayFade),
                                exit = slideOutVertically(targetOffsetY = { it }, animationSpec = sharedPlayerSpring) + fadeOut(LumaMotion.OverlayFade)
                            ) {
                                Column {
                                    MiniPlayerBar(
                                        state = playerState,
                                        onExpand = { container.playerController.expandPlayer() },
                                        onPlayPause = { container.playerController.togglePlayPause() },
                                        onSkipNext = { container.playerController.playNextInQueue() },
                                        onDismiss = { container.playerController.dismissPlayer() },
                                        progressProvider = {
                                            val d = playerState.durationMs
                                            if (d > 0L) (playerState.positionMs.toFloat() / d.toFloat()).coerceIn(0f, 1f) else 0f
                                        }
                                    )
                                    Spacer(Modifier.height(8.dp))
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer { translationY = bottomBarOffsetY }
                                    .navigationBarsPadding()
                                    .padding(horizontal = 24.dp)
                                    .padding(bottom = 12.dp)
                                    .lumaGlass(shape = RoundedCornerShape(32.dp), tokens = LocalLumaTokens.current)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(64.dp)
                                        .padding(horizontal = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val navItems = listOf(
                                        Triple(AppRoutes.HOME, stringResource(R.string.nav_home), Icons.Rounded.Home),
                                        Triple(AppRoutes.LIBRARY, stringResource(R.string.nav_subs), Icons.Rounded.Subscriptions),
                                        Triple(AppRoutes.SEARCH, stringResource(R.string.nav_search), Icons.Rounded.Search),
                                        Triple(AppRoutes.SETTINGS, stringResource(R.string.nav_settings), Icons.Rounded.Settings)
                                    )
                                    navItems.forEach { (route, label, icon) ->
                                        val selected = currentRoute == route
                                        val itemInteraction = remember { MutableInteractionSource() }
                                        val pillColor by animateColorAsState(
                                            targetValue = if (selected) LumaPink.copy(alpha = 0.18f) else Color.Transparent,
                                            animationSpec = androidx.compose.animation.core.tween(220),
                                            label = "nav_pill_$route"
                                        )
                                        val iconPop = remember { Animatable(1f) }
                                        LaunchedEffect(selected) {
                                            if (selected) {
                                                iconPop.snapTo(1f)
                                                iconPop.animateTo(1.12f, animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMedium))
                                                iconPop.animateTo(1f, animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMedium))
                                            }
                                        }
                                        val iconScale = iconPop.value
                                        val iconTint by animateColorAsState(
                                            targetValue = if (selected) LumaPink else MaterialTheme.colorScheme.onSurfaceVariant,
                                            animationSpec = androidx.compose.animation.core.tween(200),
                                            label = "nav_tint_$route"
                                        )
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center,
                                            modifier = Modifier
                                                .weight(1f)
                                                .tactilePress(itemInteraction, pressedScale = 0.92f)
                                                .clip(RoundedCornerShape(20.dp))
                                                .clickable(
                                                    interactionSource = itemInteraction,
                                                    indication = null
                                                ) {
                                                    LumaHaptics.actionPulse(haptic)
                                                    navigateTopLevel(route)
                                                }
                                                .padding(vertical = 6.dp)
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(pillColor)
                                                    .padding(horizontal = 14.dp, vertical = 3.dp)
                                            ) {
                                                Icon(
                                                    imageVector = icon,
                                                    contentDescription = label,
                                                    tint = iconTint,
                                                    modifier = Modifier.graphicsLayer {
                                                        scaleX = iconScale
                                                        scaleY = iconScale
                                                    }
                                                )
                                            }
                                            Text(
                                                text = label,
                                                fontSize = 11.sp,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                                color = if (selected) Color(0xFFF5F5F7) else LumaTextMuted
                                            )
                                        }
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
                    enterTransition = {
                        slideInHorizontally(initialOffsetX = { (it * 0.08f).toInt() }, animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)) +
                            fadeIn(LumaMotion.OverlayFade)
                    },
                    exitTransition = {
                        slideOutHorizontally(targetOffsetX = { -(it * 0.05f).toInt() }, animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)) +
                            fadeOut(LumaMotion.OverlayFade)
                    },
                    popEnterTransition = {
                        slideInHorizontally(initialOffsetX = { -(it * 0.08f).toInt() }, animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)) +
                            fadeIn(LumaMotion.OverlayFade)
                    },
                    popExitTransition = {
                        slideOutHorizontally(targetOffsetX = { (it * 0.08f).toInt() }, animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)) +
                            fadeOut(LumaMotion.OverlayFade)
                    },
                    modifier = Modifier.fillMaxSize()
                ) {
                    composable(AppRoutes.HOME) {
                        val vm: HomeViewModel = viewModel(
                            factory = HomeViewModel.Factory(
                                youTubeRepository = container.youTubeRepository,
                                libraryRepository = container.libraryRepository,
                                settingsDataStore = container.settingsDataStore,
                                innerTubeAuthClient = container.innerTubeAuthClient
                            )
                        )
                        HomeScreen(
                            viewModel = vm,
                            onVideoClick = { video, queue ->
                                container.playerController.playVideo(video, expand = true, initialQueue = queue)
                            },
                            onChannelClick = { url -> navController.navigate(AppRoutes.channel(url)) },
                            onSearchClick = { navigateTopLevel(AppRoutes.SEARCH) },
                            onVideoMenuClick = { video -> menuVideo = video },
                            bottomPadding = innerPadding.calculateBottomPadding(),
                            onSettingsClick = { navigateTopLevel(AppRoutes.SETTINGS) },
                            onAddToQueue = { video -> container.playerController.addToQueue(video) },
                            onToggleWatchLater = { video ->
                                scope.launch { container.libraryRepository.toggleWatchLater(video, currentlySaved = false) }
                            }
                        )
                    }

                    composable(AppRoutes.SEARCH) {
                        val vm: SearchViewModel = viewModel(
                            factory = SearchViewModel.Factory(
                                youTubeRepository = container.youTubeRepository,
                                libraryRepository = container.libraryRepository
                            )
                        )
                        SearchScreen(
                            viewModel = vm,
                            onVideoClick = { video, queue ->
                                container.playerController.playVideo(video, expand = true, initialQueue = queue)
                            },
                            onChannelClick = { url -> navController.navigate(AppRoutes.channel(url)) },
                            onPlaylistClick = { playlist ->
                                scope.launch {
                                    container.youTubeRepository.getPlaylistVideos(playlist.url)
                                        .onSuccess { videos ->
                                            videos.firstOrNull()?.let { first ->
                                                container.playerController.playVideo(first, expand = true, initialQueue = videos)
                                            }
                                        }
                                }
                            },
                            onVideoMenuClick = { video -> menuVideo = video },
                            onBack = {
                                navController.navigate(AppRoutes.HOME) {
                                    popUpTo(AppRoutes.HOME) { inclusive = false }
                                    launchSingleTop = true
                                }
                            },
                            bottomPadding = innerPadding.calculateBottomPadding()
                        )
                    }

                    composable(AppRoutes.LIBRARY) {
                        val vm: LibraryViewModel = viewModel(
                            factory = LibraryViewModel.Factory(container.libraryRepository)
                        )
                        LibraryScreen(
                            viewModel = vm,
                            onVideoClick = { video, queue ->
                                container.playerController.playVideo(video, expand = true, initialQueue = queue)
                            },
                            onChannelClick = { url -> navController.navigate(AppRoutes.channel(url)) },
                            onSettingsClick = { navController.navigate(AppRoutes.SETTINGS) },
                            bottomPadding = innerPadding.calculateBottomPadding()
                        )
                    }

                    composable(AppRoutes.SETTINGS) {
                        SettingsScreen(
                            appSettings = appSettings,
                            isSignedIn = googleCookie.isNotBlank(),
                            accountName = accountName,
                            accountHandle = accountHandle,
                            accountAvatarUrl = accountAvatarUrl,
                            onNavigate = { route -> navController.navigate(route) },
                            bottomPadding = innerPadding.calculateBottomPadding()
                        )
                    }

                    composable(AppRoutes.SETTINGS_ACCOUNT) {
                        AccountSettingsScreen(
                            container = container,
                            onSignInClick = { navController.navigate(AppRoutes.GOOGLE_LOGIN) },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(AppRoutes.GOOGLE_LOGIN) {
                        GoogleLoginScreen(
                            onCookieCaptured = { cookie ->
                                container.setSessionCookie(cookie)
                                scope.launch {
                                    container.settingsDataStore.saveGoogleSession(cookie = cookie)
                                    val info = container.innerTubeAuthClient.fetchAccountInfo(cookie)
                                    if (info != null) {
                                        container.settingsDataStore.saveGoogleSession(cookie, info.name, info.handle, info.avatarUrl)
                                    }
                                    runCatching {
                                        container.innerTubeAuthClient.importAllToLibrary(cookie, container.libraryRepository)
                                        container.settingsDataStore.updateLastSyncMs(System.currentTimeMillis())
                                    }
                                }
                                navController.popBackStack()
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(AppRoutes.SETTINGS_APPEARANCE) {
                        AppearanceSettingsScreen(
                            viewModel = settingsViewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(AppRoutes.SETTINGS_PLAYER) {
                        PlayerSettingsScreen(
                            viewModel = settingsViewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(AppRoutes.SETTINGS_CONTENT) {
                        ContentSettingsScreen(
                            viewModel = settingsViewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(AppRoutes.SETTINGS_BACKUP) {
                        BackupSettingsScreen(
                            viewModel = settingsViewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(AppRoutes.SETTINGS_ABOUT) {
                        AboutSettingsScreen(
                                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(
                        route = AppRoutes.CHANNEL,
                        arguments = listOf(navArgument("channelUrl") { type = NavType.StringType })
                    ) { entry ->
                        val encoded = entry.arguments?.getString("channelUrl").orEmpty()
                        val url = Uri.decode(encoded)
                        val vm: ChannelViewModel = viewModel(
                            key = url,
                            factory = ChannelViewModel.Factory(
                                channelUrl = url,
                                youTubeRepository = container.youTubeRepository,
                                libraryRepository = container.libraryRepository
                            )
                        )
                        ChannelScreen(
                            viewModel = vm,
                            onBack = { navController.popBackStack() },
                            onVideoClick = { video, queue ->
                                container.playerController.playVideo(video, expand = true, initialQueue = queue)
                            },
                            onVideoMenuClick = { video -> menuVideo = video },
                            bottomPadding = miniPlayerHeight
                        )
                    }
                }
            }

            if (!showBottomBar && hasActiveVideo && !playerState.isExpanded) {
                MiniPlayerBar(
                    state = playerState,
                    onExpand = { container.playerController.expandPlayer() },
                    onPlayPause = { container.playerController.togglePlayPause() },
                    onSkipNext = { container.playerController.playNextInQueue() },
                    onDismiss = { container.playerController.dismissPlayer() },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }

            val playerSheetSpring = spring<androidx.compose.ui.unit.IntOffset>(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
            AnimatedVisibility(
                visible = hasActiveVideo && (playerState.isExpanded || playerState.isInPipMode),
                enter = slideInVertically(
                    animationSpec = playerSheetSpring,
                    initialOffsetY = { it }
                ) + fadeIn(LumaMotion.OverlayFade),
                exit = slideOutVertically(
                    animationSpec = playerSheetSpring,
                    targetOffsetY = { it }
                ) + fadeOut(LumaMotion.OverlayFade)
            ) {
                ExpandablePlayerSheet(
                    viewModel = playerViewModel,
                    isFullscreen = isFullscreen,
                    onToggleFullscreen = { isFullscreen = !isFullscreen },
                    onEnterPip = onEnterPip,
                    onChannelClick = { url -> navController.navigate(AppRoutes.channel(url)) },
                    onAddToPlaylistClick = { video -> playlistTargetVideo = video }
                )
            }

            menuVideo?.let { video ->
                ModalBottomSheet(onDismissRequest = { menuVideo = null }) {
                    Column(modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
                        SheetActionRow(
                            icon = Icons.Rounded.PlaylistAdd,
                            label = "Add to playlist",
                            onClick = {
                                playlistTargetVideo = video
                                menuVideo = null
                            }
                        )
                    }
                }
            }

            playlistTargetVideo?.let { video ->
                AddToPlaylistDialog(
                    video = video,
                    viewModel = playerViewModel,
                    onDismiss = { playlistTargetVideo = null }
                )
            }
        }
    }
}

@Composable
private fun SheetActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface)
        Spacer(Modifier.width(16.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge)
    }
}
