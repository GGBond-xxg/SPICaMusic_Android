package me.spica27.spicamusic.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import me.spica27.navkit.path.LocalNavigationPath
import me.spica27.navkit.path.NavigationPath
import me.spica27.navkit.scene.StackScene
import me.spica27.navkit.stack.NavigationStack
import me.spica27.spicamusic.R
import me.spica27.spicamusic.ui.home.page.FinderPage
import me.spica27.spicamusic.ui.home.page.LibraryPage
import me.spica27.spicamusic.ui.home.page.MusicPage
import me.spica27.spicamusic.ui.home.player_bar.rememberBottomBarScrollConnection
import me.spica27.spicamusic.ui.player.LargeBottomPlayerBar
import me.spica27.spicamusic.ui.player.LocalPlayerViewModel
import me.spica27.spicamusic.ui.player.TabletPlayer
import me.spica27.spicamusic.ui.player.LocalTabletWaveform
import me.spica27.spicamusic.ui.player.rememberTabletWaveform
import me.spica27.spicamusic.ui.search.SearchScene
import me.spica27.spicamusic.ui.settings.SettingsScene
import org.koin.compose.viewmodel.koinActivityViewModel

/** The browser owns its navigation stack; the rail and playback pane remain outside it. */
@Composable
internal fun TabletHome() {
    val homeViewModel: HomeViewModel = koinActivityViewModel()
    val currentPage by homeViewModel.currentPage.collectAsStateWithLifecycle()
    val player = LocalPlayerViewModel.current
    val mediaItem by player.currentMediaItem.collectAsStateWithLifecycle()
    val expandRequested by homeViewModel.playerExpandRequested.collectAsStateWithLifecycle()
    val waveform = rememberTabletWaveform()
    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle, player) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, _ ->
            player.setFftSamplingEnabled(lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED))
        }
        lifecycle.addObserver(observer)
        player.setFftSamplingEnabled(lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED))
        onDispose { lifecycle.removeObserver(observer); player.setFftSamplingEnabled(false) }
    }
    val scope = rememberCoroutineScope()
    val path = remember { NavigationPath(scope, listOf(TabletBrowserScene())) }
    val scrollConnection = rememberBottomBarScrollConnection()
    var fullscreen by rememberSaveable { mutableStateOf(false) }

    BoxWithConstraints(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        val dualPane = maxWidth >= 1000.dp && maxHeight >= 600.dp
        LaunchedEffect(expandRequested, mediaItem, dualPane) {
            if (expandRequested && mediaItem != null) {
                if (!dualPane) fullscreen = true
                homeViewModel.consumePlayerExpandRequest()
            }
        }
        CompositionLocalProvider(
            LocalNavigationPath provides path,
            LocalTabletWaveform provides waveform,
            LocalBottomBarScrollConnection provides scrollConnection,
        ) {
            Row(Modifier.fillMaxSize()) {
                NavigationRail(
                    modifier = Modifier.fillMaxHeight().width(96.dp).statusBarsPadding().navigationBarsPadding(),
                    containerColor = MaterialTheme.colorScheme.background,
                    header = {
                        Image(
                            painter = painterResource(R.mipmap.ic_launcher_foreground),
                            contentDescription = stringResource(R.string.app_name),
                            modifier = Modifier.padding(vertical = 20.dp).size(48.dp).graphicsLayer { scaleX = 2f; scaleY = 2f },
                        )
                    },
                ) {
                    HomePage.entries.forEach { page ->
                        NavigationRailItem(
                            selected = currentPage == page && !path.canPop,
                            onClick = { path.navigatePrimary { homeViewModel.navigateToPage(page) } },
                            icon = { Icon(page.icon, contentDescription = null) },
                            label = { Text(stringResource(page.titleRes)) },
                            modifier = Modifier.padding(vertical = 8.dp),
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = {
                        if (path.scenes.lastOrNull() !is SearchScene) path.navigatePrimary(SearchScene())
                    }) {
                        Icon(Icons.Default.Search, stringResource(R.string.search))
                    }
                    IconButton(onClick = {
                        if (path.scenes.lastOrNull() !is SettingsScene) path.navigatePrimary(SettingsScene())
                    }) {
                        Icon(Icons.Default.Settings, stringResource(R.string.settings))
                    }
                    Spacer(Modifier.height(12.dp))
                }
                Column(Modifier.weight(1f).fillMaxHeight()) {
                    NavigationStack(
                        modifier = Modifier.weight(1f).fillMaxWidth()
                            .padding(top = 12.dp, end = 20.dp, bottom = 12.dp)
                            .clip(RoundedCornerShape(28.dp)),
                        navigationPath = path,
                    )
                    if (!dualPane && mediaItem != null) {
                        Surface(
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                            shape = RoundedCornerShape(32.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        ) {
                            LargeBottomPlayerBar(
                                mediaItem = mediaItem, coverShape = CircleShape,
                                onExpand = { fullscreen = true },
                            )
                        }
                    }
                }
                if (dualPane) {
                    Surface(
                        modifier = Modifier.padding(top = 12.dp, end = 16.dp, bottom = 12.dp).width(360.dp).fillMaxHeight(),
                        shape = RoundedCornerShape(28.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                    ) {
                        TabletPlayer(fullscreen = false, onFullscreen = { fullscreen = true }, onClose = {})
                    }
                }
            }
            BackHandler(enabled = fullscreen) { fullscreen = false }
            AnimatedVisibility(
                visible = fullscreen,
                enter = fadeIn(tween(240)) + scaleIn(tween(280), initialScale = 0.96f),
                exit = fadeOut(tween(180)) + scaleOut(tween(220), targetScale = 0.98f),
            ) {
                TabletPlayer(fullscreen = true, onFullscreen = {}, onClose = { fullscreen = false })
            }
        }
    }
}

private class TabletBrowserScene : StackScene() {
    override val transitionShadowEnabled = false
    override val transitionScaleEnabled = false
    override val transitionSlideEnabled = false

    @Composable
    override fun Content() {
        val homeViewModel: HomeViewModel = koinActivityViewModel()
        val currentPage by homeViewModel.currentPage.collectAsStateWithLifecycle()
        val state = rememberSaveableStateHolder()
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Box(Modifier.widthIn(max = 1000.dp).fillMaxSize()) {
                AnimatedContent(
                    targetState = currentPage,
                    modifier = Modifier.fillMaxSize(),
                    transitionSpec = {
                        (fadeIn(tween(220)) + slideInHorizontally(tween(260)) { it / 24 }) togetherWith
                            (fadeOut(tween(140)) + slideOutHorizontally(tween(220)) { -it / 24 })
                    },
                    label = "tablet_primary_page",
                ) { page ->
                    state.SaveableStateProvider(page.name) {
                        when (page) {
                            HomePage.Finder -> FinderPage()
                            HomePage.Music -> MusicPage()
                            HomePage.Library -> LibraryPage()
                        }
                    }
                }
            }
        }
    }
}
