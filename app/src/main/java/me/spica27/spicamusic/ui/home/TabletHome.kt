package me.spica27.spicamusic.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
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
import me.spica27.spicamusic.ui.player.LocalTabletWaveform
import me.spica27.spicamusic.ui.player.TabletPlayer
import me.spica27.spicamusic.ui.player.rememberTabletWaveform
import me.spica27.spicamusic.ui.search.SearchScene
import me.spica27.spicamusic.ui.settings.SettingsScene
import me.spica27.spicamusic.ui.widget.StaticPlayerBackdrop
import me.spica27.spicamusic.utils.albumCoverFallbackUri
import me.spica27.spicamusic.utils.rememberRetainedDominantColorFromUri
import org.koin.compose.viewmodel.koinActivityViewModel
import kotlin.math.roundToInt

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
        val observer =
            androidx.lifecycle.LifecycleEventObserver { _, _ ->
                player.setFftSamplingEnabled(lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED))
            }
        lifecycle.addObserver(observer)
        player.setFftSamplingEnabled(lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED))
        onDispose {
            lifecycle.removeObserver(observer)
            player.setFftSamplingEnabled(false)
        }
    }
    val scope = rememberCoroutineScope()
    val path = remember { NavigationPath(scope, listOf(TabletBrowserScene())) }
    val scrollConnection = rememberBottomBarScrollConnection()

    var fullscreen by rememberSaveable { mutableStateOf(false) }
    // The full-screen player stays mounted while the collapse animation runs.
    var overlayMounted by rememberSaveable { mutableStateOf(fullscreen) }
    val morph = remember { Animatable(if (fullscreen) 1f else 0f) }
    var originRect by remember { mutableStateOf(Rect.Zero) }
    var rootCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    // Cover state is shared between the side panel / mini bar and the full-screen player so the
    // artwork can travel as a single shared element and never flashes a placeholder on mount.
    var coverPainter by remember { mutableStateOf<Painter?>(null) }
    var sourceCoverRect by remember { mutableStateOf(Rect.Zero) }
    var targetCoverRect by remember { mutableStateOf(Rect.Zero) }

    // The morph backdrop matches the full-screen player's static backdrop, so the hand-off at the
    // end of the animation is invisible and the card appears to grow into the page in one take.
    val coverUri = mediaItem?.mediaMetadata?.artworkUri ?: mediaItem?.mediaMetadata?.albumCoverFallbackUri()
    val preparedCoverColor = rememberRetainedDominantColorFromUri(coverUri, MaterialTheme.colorScheme.primary)
    val coverColor by
        animateColorAsState(
            targetValue = preparedCoverColor,
            animationSpec = tween(durationMillis = 720, easing = EaseOutCubic),
            label = "TabletMorphCoverColor",
        )

    fun updateOrigin(coords: LayoutCoordinates) {
        val root = rootCoordinates ?: return
        if (!root.isAttached || !coords.isAttached) return
        originRect = root.localBoundingBoxOf(coords, clipBounds = false)
    }

    fun updateSourceCover(coords: LayoutCoordinates) {
        val root = rootCoordinates ?: return
        if (!root.isAttached || !coords.isAttached) return
        sourceCoverRect = root.localBoundingBoxOf(coords, clipBounds = false)
    }

    fun updateTargetCover(coords: LayoutCoordinates) {
        val root = rootCoordinates ?: return
        if (!root.isAttached || !coords.isAttached) return
        targetCoverRect = root.localBoundingBoxOf(coords, clipBounds = false)
    }

    // While the shared cover overlay is on screen the real artwork slots hide so the eye follows
    // one continuous image instead of a cross-faded duplicate.
    fun morphCoverVisible(): Boolean =
        overlayMounted &&
            morph.value < 0.999f &&
            sourceCoverRect.width > 0f &&
            sourceCoverRect.height > 0f

    fun openFullscreen() {
        if (fullscreen) return
        val justMounted = !overlayMounted
        fullscreen = true
        overlayMounted = true
        scope.launch {
            if (justMounted) {
                // Commit and measure the full player before the container starts growing; otherwise
                // the first animated frames compete with the player's first composition.
                withFrameNanos { }
                withFrameNanos { }
            }
            morph.animateTo(1f, tween(durationMillis = 420, easing = FastOutSlowInEasing))
        }
    }

    fun closeFullscreen() {
        if (!fullscreen) return
        fullscreen = false
        scope.launch {
            morph.animateTo(0f, tween(durationMillis = 340, easing = FastOutSlowInEasing))
            if (!fullscreen) overlayMounted = false
        }
    }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .onGloballyPositioned { rootCoordinates = it },
    ) {
        val dualPane = maxWidth >= 1000.dp && maxHeight >= 600.dp
        LaunchedEffect(expandRequested, mediaItem, dualPane) {
            if (expandRequested && mediaItem != null) {
                if (!dualPane) openFullscreen()
                homeViewModel.consumePlayerExpandRequest()
            }
        }
        // Once the morph is covered by the full-screen layer the side panel can release its
        // GL/FFT background; it is remounted as soon as the collapse starts.
        val sidebarBackground by remember {
            derivedStateOf { !fullscreen || morph.value < 0.2f }
        }
        val viewportWidthPx = with(LocalDensity.current) { maxWidth.roundToPx() }
        val viewportHeightPx = with(LocalDensity.current) { maxHeight.roundToPx() }

        CompositionLocalProvider(
            LocalNavigationPath provides path,
            LocalTabletWaveform provides waveform,
            LocalBottomBarScrollConnection provides scrollConnection,
        ) {
            Row(Modifier.fillMaxSize()) {
                NavigationRail(
                    modifier =
                        Modifier
                            .fillMaxHeight()
                            .width(96.dp)
                            .statusBarsPadding()
                            .navigationBarsPadding(),
                    containerColor = MaterialTheme.colorScheme.background,
                    header = {
                        Image(
                            painter = painterResource(R.mipmap.ic_launcher_foreground),
                            contentDescription = stringResource(R.string.app_name),
                            modifier =
                                Modifier.padding(vertical = 20.dp).size(48.dp).graphicsLayer {
                                    scaleX = 2f
                                    scaleY = 2f
                                },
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
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        // Compact portrait: keep browser and mini player above the system
                        // navigation bar so the home/back buttons never overlap the player bar.
                        .then(if (!dualPane) Modifier.navigationBarsPadding() else Modifier),
                ) {
                    NavigationStack(
                        modifier =
                            Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(top = 12.dp, end = 20.dp, bottom = 12.dp)
                                .clip(RoundedCornerShape(28.dp)),
                        navigationPath = path,
                    )
                    if (!dualPane && mediaItem != null) {
                        Surface(
                            modifier =
                                Modifier
                                    .padding(horizontal = 24.dp, vertical = 8.dp)
                                    .onGloballyPositioned { updateOrigin(it) },
                            shape = RoundedCornerShape(32.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        ) {
                            LargeBottomPlayerBar(
                                mediaItem = mediaItem,
                                coverShape = CircleShape,
                                coverModifier =
                                    Modifier
                                        .onGloballyPositioned { updateSourceCover(it) }
                                        .graphicsLayer { alpha = if (morphCoverVisible()) 0f else 1f },
                                coverPainter = coverPainter,
                                onCoverPainterReady = { coverPainter = it },
                                onExpand = { openFullscreen() },
                            )
                        }
                    }
                }
                if (dualPane) {
                    Surface(
                        modifier =
                            Modifier
                                .padding(top = 12.dp, end = 16.dp, bottom = 12.dp)
                                .width(360.dp)
                                .fillMaxHeight()
                                .onGloballyPositioned { updateOrigin(it) },
                        shape = RoundedCornerShape(28.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                    ) {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    // Keeps fading out quickly while the morphed container covers it.
                                    alpha = (1f - morph.value / 0.3f).coerceIn(0f, 1f)
                                },
                        ) {
                            TabletPlayer(
                                fullscreen = false,
                                onFullscreen = { openFullscreen() },
                                onClose = {},
                                showBackground = sidebarBackground,
                                retainedCoverPainter = coverPainter,
                                onCoverPainterReady = { coverPainter = it },
                                coverAlpha = { if (morphCoverVisible()) 0f else 1f },
                                onCoverCoordinates = { updateSourceCover(it) },
                            )
                        }
                    }
                }
            }
            if (overlayMounted) {
                TabletFullscreenMorph(
                    progress = { morph.value },
                    originRect = { originRect },
                    fullWidthPx = viewportWidthPx,
                    fullHeightPx = viewportHeightPx,
                    coverColor = coverColor,
                    surfaceColor = MaterialTheme.colorScheme.surface,
                    isDarkMode = MaterialTheme.colorScheme.surface.luminance() < 0.5f,
                    originCorner = if (dualPane) 28.dp else 32.dp,
                    modifier = Modifier.fillMaxSize().zIndex(2f),
                ) {
                    TabletPlayer(
                        fullscreen = true,
                        onFullscreen = {},
                        onClose = { closeFullscreen() },
                        visibilityProgressProvider = { tabletMorphContentAlpha(morph.value) },
                        retainedCoverPainter = coverPainter,
                        onCoverPainterReady = { coverPainter = it },
                        coverAlpha = { if (morphCoverVisible()) 0f else 1f },
                        onCoverCoordinates = { updateTargetCover(it) },
                    )
                }
                TabletMorphCover(
                    progress = { morph.value },
                    sourceRect = { sourceCoverRect },
                    targetRect = { targetCoverRect },
                    sourceCorner = if (dualPane) 22.dp else 24.dp,
                    targetCorner = 28.dp,
                    coverPainter = coverPainter,
                    modifier = Modifier.fillMaxSize().zIndex(3f),
                )
            }
            BackHandler(enabled = fullscreen) { closeFullscreen() }
        }
    }
}

private fun tabletMorphContentAlpha(progress: Float): Float = ((progress - 0.22f) / 0.5f).coerceIn(0f, 1f)

/**
 * Shared-element artwork for the tablet full-screen transition.
 *
 * A single cover layer is interpolated from the side card / mini bar artwork slot to the
 * full-screen artwork slot while the container morph runs, so the artwork appears to glide from
 * the right pane to the left of the screen instead of cross-fading between two layouts.
 */
@Composable
private fun TabletMorphCover(
    progress: () -> Float,
    sourceRect: () -> Rect,
    targetRect: () -> Rect,
    sourceCorner: Dp,
    targetCorner: Dp,
    coverPainter: Painter?,
    modifier: Modifier = Modifier,
) {
    val sourceCornerPx = with(LocalDensity.current) { sourceCorner.toPx() }
    val targetCornerPx = with(LocalDensity.current) { targetCorner.toPx() }

    fun rectAt(): Rect? {
        val f = progress().coerceIn(0f, 1f)
        if (f >= 0.999f) return null
        val source = sourceRect()
        if (source.width <= 0f || source.height <= 0f) return null
        val target = targetRect().takeIf { it.width > 0f && it.height > 0f } ?: source
        return Rect(
            lerp(source.left, target.left, f),
            lerp(source.top, target.top, f),
            lerp(source.right, target.right, f),
            lerp(source.bottom, target.bottom, f),
        )
    }

    Box(modifier) {
        Box(
            modifier =
                Modifier
                    .offset {
                        val rect = rectAt() ?: return@offset IntOffset.Zero
                        IntOffset(rect.left.roundToInt(), rect.top.roundToInt())
                    }.graphicsLayer {
                        val rect = rectAt()
                        if (rect == null) {
                            alpha = 0f
                        } else {
                            alpha = 1f
                            val radius =
                                lerp(sourceCornerPx, targetCornerPx, progress().coerceIn(0f, 1f))
                                    .coerceAtMost(minOf(rect.width, rect.height) / 2f)
                            shape = RoundedCornerShape(CornerSize(radius))
                            clip = true
                        }
                    }.layout { measurable, _ ->
                        val rect = rectAt()
                        if (rect == null) {
                            val placeable = measurable.measure(Constraints.fixed(0, 0))
                            layout(0, 0) { placeable.placeRelative(0, 0) }
                        } else {
                            val width = rect.width.roundToInt().coerceAtLeast(1)
                            val height = rect.height.roundToInt().coerceAtLeast(1)
                            val placeable = measurable.measure(Constraints.fixed(width, height))
                            layout(width, height) { placeable.placeRelative(0, 0) }
                        }
                    },
        ) {
            if (coverPainter != null) {
                Image(
                    painter = coverPainter,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                BoxWithConstraints(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primaryContainer,
                                    MaterialTheme.colorScheme.secondaryContainer,
                                ),
                            ),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    // Same 16–64dp placeholder icon scale as the real artwork slots.
                    val iconSize = (minOf(maxWidth, maxHeight) * 0.3f).coerceIn(16.dp, 64.dp)
                    Icon(
                        Icons.Default.MusicNote,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(iconSize),
                    )
                }
            }
        }
    }
}

/**
 * One-take container morph for the tablet full-screen player.
 *
 * The full player is always measured at full viewport size and stays fixed inside a rounded
 * clipping window that grows from the side card / mini bar to the whole screen. Only the clip
 * window geometry and the light backdrop/content opacity change per frame, so controls never
 * reflow during the transition.
 */
@Composable
private fun TabletFullscreenMorph(
    progress: () -> Float,
    originRect: () -> Rect,
    fullWidthPx: Int,
    fullHeightPx: Int,
    coverColor: Color,
    surfaceColor: Color,
    isDarkMode: Boolean,
    originCorner: Dp,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val fullRect = remember(fullWidthPx, fullHeightPx) { Rect(0f, 0f, fullWidthPx.toFloat(), fullHeightPx.toFloat()) }
    val originCornerPx = with(LocalDensity.current) { originCorner.toPx() }
    val fallbackOrigin =
        remember(fullWidthPx, fullHeightPx) {
            Rect(
                fullWidthPx * 0.08f,
                fullHeightPx * 0.82f,
                fullWidthPx * 0.92f,
                fullHeightPx * 0.90f,
            )
        }

    fun currentRect(): Rect {
        val f = progress().coerceIn(0f, 1f)
        val origin = originRect().takeIf { it.width > 0f && it.height > 0f } ?: fallbackOrigin
        return Rect(
            lerp(origin.left, fullRect.left, f),
            lerp(origin.top, fullRect.top, f),
            lerp(origin.right, fullRect.right, f),
            lerp(origin.bottom, fullRect.bottom, f),
        )
    }
    Box(modifier) {
        Box(
            modifier =
                Modifier
                    .offset {
                        val rect = currentRect()
                        IntOffset(rect.left.roundToInt(), rect.top.roundToInt())
                    }.graphicsLayer {
                        val f = progress().coerceIn(0f, 1f)
                        shape = RoundedCornerShape(CornerSize(lerp(originCornerPx, 0f, f)))
                        clip = true
                    }.layout { measurable, constraints ->
                        val fullW = constraints.maxWidth
                        val fullH = constraints.maxHeight
                        val rect = currentRect()
                        val width = rect.width.roundToInt().coerceIn(1, fullW)
                        val height = rect.height.roundToInt().coerceIn(1, fullH)
                        val placeable = measurable.measure(Constraints.fixed(fullW, fullH))
                        layout(width, height) {
                            // Fix the full-screen content to viewport coordinates; only the outer
                            // clipping window moves and resizes.
                            placeable.placeRelative(-rect.left.roundToInt(), -rect.top.roundToInt())
                        }
                    },
        ) {
            Box(
                Modifier.fillMaxSize().graphicsLayer {
                    alpha = (progress() / 0.18f).coerceIn(0f, 1f)
                },
            ) {
                StaticPlayerBackdrop(
                    modifier = Modifier.matchParentSize(),
                    coverColor = coverColor,
                    surfaceColor = surfaceColor,
                    isDarkMode = isDarkMode,
                )
            }
            Box(
                Modifier.fillMaxSize().graphicsLayer {
                    alpha = tabletMorphContentAlpha(progress())
                },
            ) {
                content()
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
